package com.wms.service;

import com.wms.dto.auth.LoginRequest;
import com.wms.dto.auth.LoginResponse;
import com.wms.entity.RefreshToken;
import com.wms.repository.RefreshTokenRepository;
import com.wms.security.AppUserPrincipal;
import com.wms.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${wms.jwt.refresh-token-ttl-days}")
    private long refreshTokenTtlDays;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        var authToken = new UsernamePasswordAuthenticationToken(request.username(), request.password());
        var authentication = authenticationManager.authenticate(authToken);
        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();

        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefreshToken = generateRawToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(principal.getUser());
        refreshToken.setTokenHash(sha256Hex(rawRefreshToken));
        refreshToken.setExpiresAt(OffsetDateTime.now().plusDays(refreshTokenTtlDays));
        refreshTokenRepository.save(refreshToken);

        return LoginResponse.of(accessToken, rawRefreshToken, principal.getUsername(), principal.getUser().permissionCodes());
    }

    @Transactional
    public LoginResponse refresh(String rawRefreshToken) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(sha256Hex(rawRefreshToken))
                .filter(rt -> !rt.isRevoked())
                .filter(rt -> rt.getExpiresAt().isAfter(OffsetDateTime.now()))
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired refresh token"));

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        AppUserPrincipal principal = new AppUserPrincipal(stored.getUser());
        String accessToken = jwtService.generateAccessToken(principal);
        String newRawRefreshToken = generateRawToken();

        RefreshToken next = new RefreshToken();
        next.setUser(stored.getUser());
        next.setTokenHash(sha256Hex(newRawRefreshToken));
        next.setExpiresAt(OffsetDateTime.now().plusDays(refreshTokenTtlDays));
        refreshTokenRepository.save(next);

        return LoginResponse.of(accessToken, newRawRefreshToken, principal.getUsername(), stored.getUser().permissionCodes());
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
