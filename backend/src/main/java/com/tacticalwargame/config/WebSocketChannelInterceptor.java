package com.tacticalwargame.config;

import com.tacticalwargame.infrastructure.messaging.PlayerSessionManager;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import java.security.Principal;
import java.util.UUID;

public class WebSocketChannelInterceptor implements ChannelInterceptor {

    private final PlayerSessionManager playerSessionManager;

    public WebSocketChannelInterceptor(PlayerSessionManager playerSessionManager) {
        this.playerSessionManager = playerSessionManager;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null) {
            StompCommand command = accessor.getCommand();

            if (command == StompCommand.CONNECT) {
                String playerIdStr = accessor.getFirstNativeHeader("playerId");
                String sessionId = accessor.getSessionId();

                if (playerIdStr != null && sessionId != null) {
                    try {
                        UUID playerId = UUID.fromString(playerIdStr);
                        playerSessionManager.registerSession(playerId, sessionId);

                        Principal principal = () -> playerIdStr;
                        accessor.setUser(principal);
                    } catch (IllegalArgumentException e) {
                        throw new RuntimeException("Invalid player ID", e);
                    }
                }
            } else if (command == StompCommand.DISCONNECT) {
                String sessionId = accessor.getSessionId();
                if (sessionId != null) {
                    playerSessionManager.removeSession(sessionId);
                }
            }
        }

        return message;
    }
}
