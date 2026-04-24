package com.wcsim.match;

import com.wcsim.engine.EngineEvent;
import com.wcsim.engine.MatchOutput;
import org.springframework.web.socket.WebSocketSession;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** In-memory per-stream state. The MatchWatchService manages lifecycle. */
public class ActiveStream {

    public final String streamId;
    public final Long matchId;
    public final MatchOutput output;
    public final AtomicInteger cursor = new AtomicInteger(0);
    public final AtomicInteger speed = new AtomicInteger(1);
    public final AtomicReference<WebSocketSession> session = new AtomicReference<>();
    public volatile ScheduledFuture<?> tickFuture;
    public volatile boolean finished = false;
    public volatile boolean persisted = false;

    public ActiveStream(String streamId, Long matchId, MatchOutput output) {
        this.streamId = streamId;
        this.matchId = matchId;
        this.output = output;
    }

    public boolean hasMoreEvents() {
        return cursor.get() < output.events().size();
    }

    public EngineEvent peek() {
        return output.events().get(cursor.get());
    }

    public EngineEvent advance() {
        return output.events().get(cursor.getAndIncrement());
    }
}
