package com.wcsim.match;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Component
public class StreamRegistry {

    private final ConcurrentHashMap<String, ActiveStream> streams = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, String> streamByMatch = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    public ScheduledExecutorService scheduler() { return scheduler; }

    public ActiveStream get(String streamId) { return streams.get(streamId); }

    public ActiveStream getByMatchId(Long matchId) {
        String streamId = streamByMatch.get(matchId);
        return streamId == null ? null : streams.get(streamId);
    }

    public void put(ActiveStream s) {
        streams.put(s.streamId, s);
        streamByMatch.put(s.matchId, s.streamId);
    }

    public void remove(String streamId) {
        ActiveStream s = streams.remove(streamId);
        if (s != null) streamByMatch.remove(s.matchId);
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }
}
