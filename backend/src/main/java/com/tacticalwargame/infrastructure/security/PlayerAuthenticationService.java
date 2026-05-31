package com.tacticalwargame.infrastructure.security;

import com.tacticalwargame.interfaces.dto.ApiResponse;
import com.tacticalwargame.interfaces.dto.LoginRequest;
import com.tacticalwargame.interfaces.dto.LoginResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PlayerAuthenticationService {

    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    private final Map<String, PlayerCredentials> playerCredentials = new HashMap<>();

    @Autowired
    public PlayerAuthenticationService(JwtTokenProvider jwtTokenProvider, PasswordEncoder passwordEncoder) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
        initializeDefaultPlayers();
    }

    private void initializeDefaultPlayers() {
        registerPlayer(UUID.fromString("00000000-0000-0000-0000-000000000001"), "player1", "password1");
        registerPlayer(UUID.fromString("00000000-0000-0000-0000-000000000002"), "player2", "password2");
        registerPlayer(UUID.fromString("00000000-0000-0000-0000-000000000003"), "player3", "password3");
    }

    public void registerPlayer(UUID playerId, String username, String password) {
        String encodedPassword = passwordEncoder.encode(password);
        playerCredentials.put(username, new PlayerCredentials(playerId, username, encodedPassword));
    }

    public ApiResponse<LoginResponse> login(LoginRequest request) {
        PlayerCredentials credentials = playerCredentials.get(request.getUsername());

        if (credentials == null) {
            return ApiResponse.error("Invalid username or password");
        }

        if (!passwordEncoder.matches(request.getPassword(), credentials.getPasswordHash())) {
            return ApiResponse.error("Invalid username or password");
        }

        String token = jwtTokenProvider.generateToken(credentials.getPlayerId(), credentials.getUsername());
        String refreshToken = jwtTokenProvider.generateRefreshToken(credentials.getPlayerId(), credentials.getUsername());

        LoginResponse response = LoginResponse.builder()
                .playerId(credentials.getPlayerId())
                .username(credentials.getUsername())
                .token(token)
                .refreshToken(refreshToken)
                .expiresIn(jwtTokenProvider.getExpirationTime())
                .refreshExpiresIn(jwtTokenProvider.getRefreshExpirationTime())
                .build();

        return ApiResponse.success("Login successful", response);
    }

    public ApiResponse<LoginResponse> refreshToken(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            return ApiResponse.error("Invalid refresh token");
        }

        UUID playerId = jwtTokenProvider.getPlayerIdFromToken(refreshToken);
        String username = jwtTokenProvider.getUsernameFromToken(refreshToken);

        String newToken = jwtTokenProvider.generateToken(playerId, username);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(playerId, username);

        LoginResponse response = LoginResponse.builder()
                .playerId(playerId)
                .username(username)
                .token(newToken)
                .refreshToken(newRefreshToken)
                .expiresIn(jwtTokenProvider.getExpirationTime())
                .refreshExpiresIn(jwtTokenProvider.getRefreshExpirationTime())
                .build();

        return ApiResponse.success("Token refreshed", response);
    }

    public boolean validatePlayer(UUID playerId, String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            return false;
        }

        UUID tokenPlayerId = jwtTokenProvider.getPlayerIdFromToken(token);
        return playerId.equals(tokenPlayerId);
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class PlayerCredentials {
        private UUID playerId;
        private String username;
        private String passwordHash;
    }
}
