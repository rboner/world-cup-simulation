package com.wcsim.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.tournament.TournamentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT)
class WatchEndpointTest {

    @Autowired private RatingService ratingService;
    @Autowired private TournamentService tournamentService;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TestRestTemplate rest;
    @LocalServerPort private int port;

    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        tournamentService.reset();
    }

    @Test
    void postWatchReturnsStreamIdAndMatchTransitionsToLive() {
        Match m = matchRepo.findByStage(MatchStage.GROUP).get(0);
        var resp = rest.postForObject("/api/matches/" + m.getId() + "/watch",
                new HttpEntity<>("", new HttpHeaders()), Map.class);
        assertThat(resp.get("streamId")).isInstanceOf(String.class);
        assertThat((String) resp.get("wsUrl")).startsWith("/ws/matches/");
        assertThat(matchRepo.findById(m.getId()).orElseThrow().getStatus()).isEqualTo(MatchStatus.LIVE);
    }

    @Test
    void wsConnectThenSkipPersistsAllEventsAndCompletesMatch() throws Exception {
        Match m = matchRepo.findByStage(MatchStage.GROUP).get(0);
        @SuppressWarnings("unchecked")
        Map<String, Object> watchResp = rest.postForObject(
                "/api/matches/" + m.getId() + "/watch",
                new HttpEntity<>("", new HttpHeaders()), Map.class);
        String streamId = (String) watchResp.get("streamId");

        URI wsUri = URI.create("ws://localhost:" + port + "/ws/matches/" + streamId);
        List<JsonNode> received = new CopyOnWriteArrayList<>();
        CountDownLatch finishedLatch = new CountDownLatch(1);

        WebSocketHandler handler = new AbstractWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
                JsonNode node = json.readTree(message.getPayload());
                received.add(node);
                if ("FINISHED".equals(node.path("type").asText())) finishedLatch.countDown();
            }
        };

        StandardWebSocketClient client = new StandardWebSocketClient();
        WebSocketSession session = client.execute(handler, null, wsUri).get(5, TimeUnit.SECONDS);
        // Send SKIP immediately to avoid waiting 90 seconds.
        session.sendMessage(new TextMessage("{\"type\":\"SKIP\"}"));

        assertThat(finishedLatch.await(30, TimeUnit.SECONDS)).as("FINISHED frame").isTrue();
        try { session.close(CloseStatus.NORMAL); } catch (Exception ignored) {}

        // Allow async persistence to settle.
        Thread.sleep(500);
        Match reloaded = matchRepo.findById(m.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.COMPLETED);
        assertThat(reloaded.getHomeScore()).isNotNull();

        // Saw at least one EVENT frame and one FINISHED frame.
        assertThat(received).anySatisfy(n -> assertThat(n.path("type").asText()).isEqualTo("EVENT"));
        assertThat(received).anySatisfy(n -> assertThat(n.path("type").asText()).isEqualTo("FINISHED"));
    }
}
