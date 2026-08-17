package com.poultrysaas.auth.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}
