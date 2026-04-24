package com.wcsim.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wcsim.match.MatchWatchService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final MatchWatchService watchService;
    private final ObjectMapper json = new ObjectMapper();

    public MatchWebSocketHandler(MatchWatchService watchService) {
        this.watchService = watchService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String streamId = streamIdFromSession(session);
        if (streamId == null) {
            try { session.close(CloseStatus.BAD_DATA); } catch (Exception ignored) {}
            return;
        }
        watchService.attachSession(streamId, session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String streamId = streamIdFromSession(session);
        if (streamId == null) return;
        try {
            JsonNode node = json.readTree(message.getPayload());
            String type = node.path("type").asText("");
            switch (type) {
                case "SET_SPEED" -> watchService.setSpeed(streamId, node.path("speed").asInt(1));
                case "SKIP" -> watchService.skip(streamId);
                default -> {}
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String streamId = streamIdFromSession(session);
        if (streamId != null) watchService.onSessionClosed(streamId);
    }

    private String streamIdFromSession(WebSocketSession session) {
        if (session.getUri() == null) return null;
        String path = session.getUri().getPath();
        // e.g. /ws/matches/abc123 → take last segment
        int slash = path.lastIndexOf('/');
        return slash < 0 ? null : path.substring(slash + 1);
    }
}
