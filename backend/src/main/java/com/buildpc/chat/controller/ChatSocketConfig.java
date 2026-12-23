package com.buildpc.chat.controller;

import java.util.Map;

import com.buildpc.chat.service.ChatLive;
import com.buildpc.common.security.WebOriginGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

@Configuration(proxyBeanMethods = false)
@EnableWebSocket
@RequiredArgsConstructor
class ChatSocketConfig implements WebSocketConfigurer {

    private final ChatLive live;
    private final WebOriginGuard origins;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(live, "/api/v1/chat").setAllowedOriginPatterns("*").addInterceptors(new FromTheShop());
    }

    private final class FromTheShop implements HandshakeInterceptor {

        @Override
        public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                WebSocketHandler handler, Map<String, Object> attributes) {
            var allowed = origins.allows(request.getHeaders().getOrigin());
            if (!allowed) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
            }
            return allowed;
        }

        @Override
        public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler handler,
                Exception exception) {
        }
    }
}
