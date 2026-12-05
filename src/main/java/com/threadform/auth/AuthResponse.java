package com.threadform.auth;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, AuthUser user) {
}
