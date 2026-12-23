package com.buildpc.chat.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

class ChatLiveTest {

    private static final int WAIT = 2_000;
    private static final Instant START = Instant.parse("2027-01-04T02:00:00Z");

    private final JwtDecoder tokens = mock(JwtDecoder.class);
    private Instant now = START;
    private ChatLive live;

    @BeforeEach
    void setUp() {
        var clock = mock(Clock.class);
        when(clock.instant()).thenAnswer(call -> now);
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
        live = new ChatLive(tokens, clock);
        token("an", 1);
        token("binh", 2);
        token("staff", 3, "chat:reply");
        when(tokens.decode("wrong")).thenThrow(new BadJwtException("wrong"));
    }

    @Test
    void only_the_customer_and_the_staff_hear_of_a_message() throws Exception {
        var an = loggedIn("an");
        var binh = loggedIn("binh");
        var staff = loggedIn("staff");
        live.tell(new ChatChanged(1));
        verify(an, timeout(WAIT)).sendMessage(any());
        verify(staff, timeout(WAIT)).sendMessage(any());
        verify(binh, after(200).never()).sendMessage(any());
    }

    @Test
    void nobody_listens_without_a_valid_token() throws Exception {
        var silent = open("silent");
        var wrong = open("wrong");
        live.handleTextMessage(wrong, new TextMessage("wrong"));
        verify(wrong).close(argThat(status -> status.getCode() == 4401));
        live.tell(new ChatChanged(1));
        verify(silent, after(200).never()).sendMessage(any());
        live.closeSilent();
        verify(silent, never()).close(any());
        now = START.plus(Duration.ofSeconds(11));
        live.closeSilent();
        verify(silent).close(any());
    }

    @Test
    void a_token_that_ended_closes_the_connection() throws Exception {
        var staff = loggedIn("staff");
        when(tokens.decode("staff")).thenThrow(new BadJwtException("ended"));
        live.tell(new ChatChanged(1));
        verify(staff, timeout(WAIT)).close(argThat(status -> status.getCode() == 4401));
        verify(staff, never()).sendMessage(any());
    }

    @Test
    void a_closed_connection_is_forgotten() throws Exception {
        var an = loggedIn("an");
        live.afterConnectionClosed(an, CloseStatus.GOING_AWAY);
        live.tell(new ChatChanged(1));
        verify(an, after(200).never()).sendMessage(any());
    }

    private WebSocketSession loggedIn(String token) throws Exception {
        var session = open(token);
        live.handleTextMessage(session, new TextMessage(token));
        verify(session).sendMessage(any());
        clearInvocations(session);
        return session;
    }

    private WebSocketSession open(String id) {
        var session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        when(session.isOpen()).thenReturn(true);
        live.afterConnectionEstablished(session);
        return session;
    }

    private void token(String value, long user, String... permissions) {
        var jwt = Jwt.withTokenValue(value).header("alg", "none").subject(String.valueOf(user))
                .claim("permissions", List.of(permissions)).build();
        when(tokens.decode(value)).thenReturn(jwt);
    }
}
