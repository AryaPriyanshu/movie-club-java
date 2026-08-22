package com.movieclub.api.club.watchroom;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.*;

import java.util.Arrays;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final WatchRoomWebSocketHandler handler; private final WatchRoomHandshakeInterceptor interceptor;
    private final String[] allowedOrigins;
    public WebSocketConfig(WatchRoomWebSocketHandler handler,WatchRoomHandshakeInterceptor interceptor,
                           @Value("${movieclub.websocket.allowed-origins:http://localhost:3000,http://127.0.0.1:3000}") String allowedOrigins){
        this.handler=handler;this.interceptor=interceptor;
        this.allowedOrigins= Arrays.stream(allowedOrigins.split(",")).map(String::trim).filter(value -> !value.isBlank()).toArray(String[]::new);
    }
    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry){registry.addHandler(handler,"/ws/watch-room").addInterceptors(interceptor).setAllowedOrigins(allowedOrigins);}
}
