package com.wms.service;

import com.wms.AbstractIntegrationTest;
import com.wms.dto.auth.LoginRequest;
import com.wms.dto.auth.LoginResponse;
import com.wms.dto.cyclecount.CreateCycleCountRequest;
import com.wms.dto.cyclecount.CycleCountLineRequest;
import com.wms.entity.Locator;
import com.wms.support.TestAuth;
import com.wms.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Real login (BCrypt + JWT) and real RBAC enforcement (@PreAuthorize backed by DB-seeded roles/permissions). */
class AuthAndRbacTest extends AbstractIntegrationTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private CycleCountService cycleCountService;
    @Autowired
    private TestAuth testAuth;
    @Autowired
    private TestDataFactory testDataFactory;

    @AfterEach
    void clearAuth() {
        testAuth.clear();
    }

    @Test
    void login_withCorrectPassword_returnsAccessAndRefreshTokenAndPermissions() {
        LoginResponse response = authService.login(new LoginRequest("wworker", "Password123!"));
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.permissions()).contains("PUTAWAY_EXECUTE", "PICK_ALLOCATE");
    }

    @Test
    void login_withWrongPassword_isRejected() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("wworker", "wrong-password")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_withTheLoginResponsesToken_issuesANewAccessToken() {
        LoginResponse login = authService.login(new LoginRequest("wworker", "Password123!"));
        LoginResponse refreshed = authService.refresh(login.refreshToken());
        assertThat(refreshed.accessToken()).isNotBlank();
        assertThat(refreshed.accessToken()).isNotEqualTo(login.accessToken());
    }

    @Test
    void workerWithoutCycleCountPostPermission_isDeniedByRealMethodSecurity() {
        testAuth.loginAs("wmanager");
        Locator locator = testDataFactory.newLocator(new BigDecimal("100"));
        var cycleCount = cycleCountService.createCycleCount(new CreateCycleCountRequest(
                testDataFactory.mainWarehouse().getId(),
                List.of(new CycleCountLineRequest("ITEM-10021", locator.getId()))), "wmanager");

        testAuth.loginAs("wworker");
        // wworker holds CYCLECOUNT_COUNT/VIEW but NOT CYCLECOUNT_POST or CYCLECOUNT_CREATE
        // (see V2 seed) - a real @PreAuthorize check against the real permission set, not a stub.
        assertThatThrownBy(() -> cycleCountService.postCycleCount(cycleCount.id(), "wworker"))
                .isInstanceOf(AccessDeniedException.class);
    }
}
