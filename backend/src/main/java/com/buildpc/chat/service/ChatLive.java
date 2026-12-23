package com.buildpc.chat.service;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.buildpc.common.security.AccessTokenClaims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

// Why: it only says that something changed; the messages come from the API, so none is lost with a connection.
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatLive extends TextWebSocketHandler {

    private static final CloseStatus LOGIN_NEEDED = new CloseStatus(4401, "Login needed");
    private static final Duration TIME_TO_LOG_IN = Duration.ofSeconds(10);
    private static final TextMessage CHANGED = new TextMessage("changed");
    private static final int LONGEST_TOKEN = 8 * 1024;
    private static final int SEND_LIMIT_MS = 5_000;

    private record Listener(WebSocketSession socket, Instant openedAt, String token, long userId, boolean staff) {

        @Override
        public String toString() {
            return "Listener[userId=" + userId + "]";
        }
    }

    private final Map<String, Listener> listeners = new ConcurrentHashMap<>();
    private final JwtDecoder tokens;
    private final Clock clock;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        session.setTextMessageSizeLimit(LONGEST_TOKEN);
        var socket = new ConcurrentWebSocketSessionDecorator(session, SEND_LIMIT_MS, LONGEST_TOKEN);
        listeners.put(session.getId(), new Listener(socket, clock.instant(), null, 0, false));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        var known = listeners.get(session.getId());
        if (known == null) {
            return;
        }
        try {
            var token = tokens.decode(message.getPayload());
            var listener = new Listener(known.socket(), known.openedAt(), message.getPayload(),
                    Long.parseLong(token.getSubject()), mayReply(token));
            listeners.put(session.getId(), listener);
            send(listener);
        } catch (JwtException e) {
            close(known);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        listeners.remove(session.getId());
    }

    @TransactionalEventListener
    void tell(ChatChanged change) {
        listeners.values().stream()
                .filter(each -> each.token() != null && (each.staff() || each.userId() == change.customerId()))
                .forEach(each -> Thread.ofVirtual().start(() -> sendIfStillAllowed(each)));
    }

    @Scheduled(fixedDelayString = "PT15S")
    void closeSilent() {
        var latest = clock.instant().minus(TIME_TO_LOG_IN);
        listeners.values().stream().filter(each -> each.token() == null && each.openedAt().isBefore(latest))
                .forEach(ChatLive::close);
    }

    private void sendIfStillAllowed(Listener listener) {
        try {
            tokens.decode(listener.token());
            send(listener);
        } catch (JwtException e) {
            close(listener);
        }
    }

    private static boolean mayReply(Jwt token) {
        var permissions = token.getClaimAsStringList(AccessTokenClaims.PERMISSIONS);
        return permissions != null && permissions.contains("chat:reply");
    }

    private static void send(Listener listener) {
        try {
            listener.socket().sendMessage(CHANGED);
        } catch (IOException | IllegalStateException e) {
            log.debug("A chat connection is gone: {}", e.getMessage());
        }
    }

    private static void close(Listener listener) {
        try {
            listener.socket().close(LOGIN_NEEDED);
        } catch (IOException e) {
            log.debug("A chat connection is gone: {}", e.getMessage());
        }
    }
}
