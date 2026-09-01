package com.wms.dto.auth;

import java.util.Set;

public record LoginResponse(String accessToken, String refreshToken, String username, Set<String> permissions) {
    public static LoginResponse of(String accessToken, String refreshToken, String username, Set<String> permissions) {
        return new LoginResponse(accessToken, refreshToken, username, permissions);
    }
}
