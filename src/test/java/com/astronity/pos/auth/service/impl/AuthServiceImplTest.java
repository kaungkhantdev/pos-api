package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.dto.RefreshRequest;
import com.astronity.pos.auth.exception.AccountDisabledException;
import com.astronity.pos.auth.exception.AccountLockedException;
import com.astronity.pos.auth.exception.InvalidCredentialsException;
import com.astronity.pos.auth.service.JwtTokenService;
import com.astronity.pos.auth.service.RefreshTokenService;
import com.astronity.pos.user.dto.UserAccountResponse;
import com.astronity.pos.user.enums.UserStatus;
import com.astronity.pos.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.astronity.pos.common.audit.AuditAction;
import com.astronity.pos.common.audit.AuditLogger;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.*;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-19T08:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);
    private static final String HASH = "$2a$10$hash";

    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtTokenService jwtTokenService;
    @Mock RefreshTokenService refreshTokenService;
    @Mock UserService userService;
    @Mock AuditLogger auditLogger;

    AuthServiceImpl authService;
    final LoginResponse expected = new LoginResponse("access-token", "raw-refresh-token");

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userService, passwordEncoder, jwtTokenService, refreshTokenService, CLOCK, auditLogger);
    }

    // ---------- login ----------

    @Test
    void login_rejectsUnknownUsername() {
        when(userService.findAccount("nobody")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("nobody", "secret")));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void login_rejectsWrongPassword_andCountsTheAttempt() {
        UserAccountResponse account = account(UserStatus.active, 1, null);
        when(userService.findAccount("admin")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("wrong", HASH)).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("admin", "wrong")));

        verify(userService).recordLoginFailure(1L, 2, null);
        verify(userService, never()).recordLoginSuccess(any(), any());
    }

    @Test
    void login_locksAccountFor15Minutes_onFifthWrongPassword() {
        UserAccountResponse account = account(UserStatus.active, 4, null);
        when(userService.findAccount("admin")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("wrong", HASH)).thenReturn(false);

        assertThrows(AccountLockedException.class,
                () -> authService.login(new LoginRequest("admin", "wrong")));

        verify(userService).recordLoginFailure(1L, 5, NOW.plusMinutes(15));
    }

    @Test
    void login_rejectsDisabledUser_withoutCheckingPassword() {
        when(userService.findAccount("admin"))
                .thenReturn(Optional.of(account(UserStatus.disabled, 0, null)));

        assertThrows(AccountDisabledException.class,
                () -> authService.login(new LoginRequest("admin", "secret")));
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void login_rejectsLockedUser_evenWithCorrectPassword() {
        when(userService.findAccount("admin"))
                .thenReturn(Optional.of(account(UserStatus.active, 5, NOW.plusMinutes(5))));

        assertThrows(AccountLockedException.class,
                () -> authService.login(new LoginRequest("admin", "secret")));
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void login_allowsUser_whenLockHasExpired() {
        UserAccountResponse account = account(UserStatus.active, 5, NOW.minusMinutes(1));
        when(userService.findAccount("admin")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("secret", HASH)).thenReturn(true);
        when(jwtTokenService.generateToken(account)).thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(1L)).thenReturn("raw-refresh-token");

        LoginResponse result = authService.login(new LoginRequest("admin", "secret"));

        assertEquals(expected, result);
        verify(userService).recordLoginSuccess(1L, NOW);
        verify(userService, never()).recordLoginFailure(anyLong(), anyInt(), any());
    }

    // ---------- refresh ----------

    @Test
    void refresh_issuesNewTokens() {
        UserAccountResponse account = account(UserStatus.active, 0, null);
        when(refreshTokenService.consumeRefreshToken("raw-refresh-token")).thenReturn(1L);
        when(userService.getAccount(1L)).thenReturn(account);
        when(jwtTokenService.generateToken(account)).thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(1L)).thenReturn("raw-refresh-token");

        assertEquals(expected, authService.refresh(new RefreshRequest("raw-refresh-token")));
    }

    @Test
    void refresh_rejectsUserDisabledAfterLogin() {
        when(refreshTokenService.consumeRefreshToken("raw-refresh-token")).thenReturn(1L);
        when(userService.getAccount(1L)).thenReturn(account(UserStatus.disabled, 0, null));

        assertThrows(AccountDisabledException.class,
                () -> authService.refresh(new RefreshRequest("raw-refresh-token")));
        verify(refreshTokenService, never()).createRefreshToken(any());
    }

    // ---------- logout ----------

    @Test
    void logout_revokesRefreshToken() {
        authService.logout(new RefreshRequest("raw-refresh-token"));
        verify(refreshTokenService).revokeRefreshToken("raw-refresh-token");
    }

    private UserAccountResponse account(UserStatus status, int failedAttempts, LocalDateTime lockedUntil) {
        return new UserAccountResponse(1L, "admin", HASH, status, failedAttempts, lockedUntil);
    }

    @Test
    void everySignInIsWrittenToTheActivityLog() {
        when(userService.findAccount("nobody")).thenReturn(java.util.Optional.empty());
        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new com.astronity.pos.auth.dto.LoginRequest("nobody", "x")));
        verify(auditLogger).record(isNull(), eq(AuditAction.failed_signin), eq("user"), isNull(), eq("nobody"), eq(false), anyString());
    }

    @Test
    void ordinalsReadNaturally() {
        assertEquals("1st", AuthServiceImpl.ordinal(1));
        assertEquals("2nd", AuthServiceImpl.ordinal(2));
        assertEquals("3rd", AuthServiceImpl.ordinal(3));
        assertEquals("5th", AuthServiceImpl.ordinal(5));
        assertEquals("11th", AuthServiceImpl.ordinal(11));
        assertEquals("22nd", AuthServiceImpl.ordinal(22));
    }
}
