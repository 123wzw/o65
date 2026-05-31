package com.tacticalwargame.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    private UUID playerId;
    private String username;
    private String token;
    private String refreshToken;
    private long expiresIn;
    private long refreshExpiresIn;
}
