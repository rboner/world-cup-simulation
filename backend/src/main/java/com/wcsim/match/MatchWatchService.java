package com.wcsim.match;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.engine.EngineEvent;
import com.wcsim.engine.MatchEngine;
import com.wcsim.engine.MatchInput;
import com.wcsim.engine.MatchOutput;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import com.wcsim.tournament.TournamentService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class MatchWatchService {

    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final TeamRepository teamRepo;
    private final TournamentRepository tournamentRepo;
    private final LineupBuilder lineupBuilder;
    private final StreamRegistry registry;
    private final TournamentService tournamentService;
    private final MatchEngine engine = new MatchEngine();
    private final ObjectMapper json = new ObjectMapper();

    public MatchWatchService(MatchRepository matchRepo,
                              MatchEventRepository eventRepo,
                              TeamRepository teamRepo,
                              TournamentRepository tournamentRepo,
                              LineupBuilder lineupBuilder,
                              StreamRegistry registry,
                              @Lazy TournamentService tournamentService) {
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
        this.teamRepo = teamRepo;
        this.tournamentRepo = tournamentRepo;
        this.lineupBuilder = lineupBuilder;
        this.registry = registry;
        this.tournamentService = tournamentService;
    }

    @Transactional
    public synchronized String startWatch(Long matchId) {
        ActiveStream existing = registry.getByMatchId(matchId);
        if (existing != null && !existing.finished) {
            return existing.streamId;
        }

        Match match = matchRepo.findById(matchId).orElseThrow(() ->
                new IllegalArgumentException("Match not found: " + matchId));
        if (match.getStatus() != MatchStatus.PENDING) {
            throw new IllegalStateException("Match " + matchId + " is not PENDING (status=" + match.getStatus() + ")");
        }
        if (match.getHomeTeamId() == null || match.getAwayTeamId() == null) {
            throw new IllegalStateException("Match " + matchId + " has unresolved teams");
        }

        Team home = teamRepo.findById(match.getHomeTeamId()).orElseThrow();
        Team away = teamRepo.findById(match.getAwayTeamId()).orElseThrow();
        long seed = seedFor(match);
        MatchOutput output = engine.simulate(new MatchInput(
                lineupBuilder.buildFor(home), lineupBuilder.buildFor(away), seed));

        match.setStatus(MatchStatus.LIVE);
        matchRepo.save(match);

        String streamId = UUID.randomUUID().toString();
        ActiveStream stream = new ActiveStream(streamId, matchId, output);
        registry.put(stream);
        return streamId;
    }

    public void attachSession(String streamId, WebSocketSession session) {
        ActiveStream stream = registry.get(streamId);
        if (stream == null) {
            try { session.close(); } catch (IOException ignored) {}
            return;
        }
        stream.session.set(session);
        scheduleNextTick(stream);
    }

    public void setSpeed(String streamId, int speed) {
        ActiveStream s = registry.get(streamId);
        if (s != null && (speed == 1 || speed == 2)) {
            s.speed.set(speed);
        }
    }

    public synchronized void skip(String streamId) {
        ActiveStream s = registry.get(streamId);
        if (s == null || s.finished) return;
        // Burst-send all remaining events.
        while (s.hasMoreEvents()) {
            EngineEvent e = s.advance();
            sendFrame(s, "EVENT", Map.of("event", eventDto(e)));
        }
        finishAndClose(s);
    }

    public void onSessionClosed(String streamId) {
        ActiveStream s = registry.get(streamId);
        if (s == null) return;
        // Persist whatever the engine produced and mark COMPLETED.
        if (!s.persisted) finishAndClose(s);
    }

    private void scheduleNextTick(ActiveStream s) {
        if (s.finished || !s.hasMoreEvents()) {
            finishAndClose(s);
            return;
        }
        EngineEvent next = s.peek();
        EngineEvent prev = s.cursor.get() == 0 ? null
                : s.output.events().get(s.cursor.get() - 1);
        int prevMinute = prev == null ? 1 : prev.minute();
        int delayMinutes = Math.max(0, next.minute() - prevMinute);
        long wallMs = Math.max(50L, (delayMinutes * 1000L) / s.speed.get());

        s.tickFuture = registry.scheduler().schedule(() -> tick(s), wallMs, TimeUnit.MILLISECONDS);
    }

    private void tick(ActiveStream s) {
        if (s.finished || !s.hasMoreEvents()) {
            finishAndClose(s);
            return;
        }
        WebSocketSession session = s.session.get();
        if (session == null || !session.isOpen()) {
            // Client gone — wrap up.
            finishAndClose(s);
            return;
        }
        EngineEvent e = s.advance();
        sendFrame(s, "EVENT", Map.of("event", eventDto(e)));
        sendFrame(s, "CLOCK", Map.of("minute", e.minute()));
        scheduleNextTick(s);
    }

    private synchronized void finishAndClose(ActiveStream s) {
        if (s.finished) return;
        s.finished = true;
        if (!s.persisted) {
            persistAll(s);
            s.persisted = true;
        }
        sendFrame(s, "FINISHED", Map.of(
                "homeScore", s.output.homeScore(),
                "awayScore", s.output.awayScore()));
        WebSocketSession session = s.session.get();
        if (session != null && session.isOpen()) {
            try { session.close(); } catch (IOException ignored) {}
        }
        registry.remove(s.streamId);
        // Auto-advance tournament if this match completed a stage.
        try {
            tournamentService.autoAdvanceIfStageComplete();
        } catch (Exception ignored) {}
    }

    @Transactional
    public void persistAll(ActiveStream s) {
        Match match = matchRepo.findById(s.matchId).orElse(null);
        if (match == null) return;
        Team home = teamRepo.findById(match.getHomeTeamId()).orElseThrow();
        Team away = teamRepo.findById(match.getAwayTeamId()).orElseThrow();
        for (EngineEvent e : s.output.events()) {
            MatchEvent row = new MatchEvent();
            row.setMatchId(s.matchId);
            row.setMinute(e.minute());
            row.setType(e.type());
            row.setPrimaryPlayerId(e.primaryPlayerId());
            row.setSecondaryPlayerId(e.secondaryPlayerId());
            Long engineTeamId = e.teamId();
            if (engineTeamId == null || engineTeamId == 1L) row.setTeamId(home.getId());
            else if (engineTeamId == 2L) row.setTeamId(away.getId());
            else row.setTeamId(engineTeamId);
            row.setDescription(e.description());
            eventRepo.save(row);
        }
        match.setStatus(MatchStatus.COMPLETED);
        match.setHomeScore(s.output.homeScore());
        match.setAwayScore(s.output.awayScore());
        match.setPlayedAt(Instant.now());
        matchRepo.save(match);
    }

    private void sendFrame(ActiveStream s, String type, Map<String, Object> payload) {
        WebSocketSession session = s.session.get();
        if (session == null || !session.isOpen()) return;
        Map<String, Object> frame = new LinkedHashMap<>();
        frame.put("type", type);
        frame.putAll(payload);
        try {
            session.sendMessage(new TextMessage(json.writeValueAsString(frame)));
        } catch (IOException ignored) {}
    }

    private Map<String, Object> eventDto(EngineEvent e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("minute", e.minute());
        m.put("type", e.type().name());
        m.put("primaryPlayerId", e.primaryPlayerId());
        m.put("secondaryPlayerId", e.secondaryPlayerId());
        m.put("teamId", e.teamId());
        m.put("description", e.description());
        return m;
    }

    private long seedFor(Match match) {
        int version = tournamentRepo.findById(1L)
                .map(t -> t.getTournamentVersion()).orElse(1);
        long h = 17L;
        h = h * 31 + match.getId();
        h = h * 31 + match.getHomeTeamId();
        h = h * 31 + match.getAwayTeamId();
        h = h * 31 + version;
        return h;
    }
}
