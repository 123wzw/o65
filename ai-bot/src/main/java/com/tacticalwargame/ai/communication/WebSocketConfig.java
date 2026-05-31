package com.tacticalwargame.ai.communication;

import com.tacticalwargame.ai.config.AIBotProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.client.WebSocketConnectionManager;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class WebSocketConfig {

    private final AIBotProperties properties;
    private final GameEventListener gameEventListener;

    @Bean
    public StandardWebSocketClient webSocketClient() {
        return new StandardWebSocketClient();
    }

    @Bean
    public WebSocketConnectionManager webSocketConnectionManager() {
        WebSocketConnectionManager manager = new WebSocketConnectionManager(
                webSocketClient(),
                gameEventListener,
                properties.getWebsocket().getServerUrl()
        );
        manager.setAutoStartup(false);
        return manager;
    }
}
