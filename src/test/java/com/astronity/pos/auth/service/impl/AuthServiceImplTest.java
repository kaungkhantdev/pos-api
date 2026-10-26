package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.dto.RefreshRequest;
import com.astronity.pos.auth.entity.User;
import com.astronity.pos.auth.enums.UserStatus;
import com.astronity.pos.auth.exception.AccountDisabledException;
import com.astronity.pos.auth.exception.AccountLockedException;
import com.astronity.pos.auth.exception.InvalidCredentialsException;
import com.astronity.pos.auth.repository.UserRepository;
import com.astronity.pos.auth.service.JwtTokenService;
import com.astronity.pos.auth.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;


import java.time.*;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-10-19T08:00:00Z"),
            ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    @Mock
    UserRepository userRepository;
    @Mock
    PasswordEncoder passwordEncoder;
    @Mock
    JwtTokenService jwtTokenService;
    @Mock
    RefreshTokenService refreshTokenService;

    AuthServiceImpl authService;
    User user;
    RefreshRequest refreshRequest;
    LoginResponse loginResponse;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(
                userRepository,
                passwordEncoder,
                jwtTokenService,
                refreshTokenService,
                CLOCK
        );
        user = activeUser();
        refreshRequest = new RefreshRequest("raw-refresh-token");
        loginResponse = new LoginResponse("access-token", "raw-refresh-token");
    }

    @Test
    void login_rejectsUnkNOWnUsername()
    {
        LoginRequest loginRequest = new LoginRequest("nobody", "secret");
        when(userRepository.findByUsername("nobody"))
                .thenReturn(Optional.empty());
        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(loginRequest)
        );
    }

    @Test
    void login_rejectsWrongPassword_andCountsTheAttempt()
    {
        LoginRequest loginRequest = new LoginRequest(user.getUsername(), "wrong");

        User user = activeUser();
        user.setFailedLoginAttempts(1);

        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash()))
                .thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(loginRequest)
        );

        assertEquals(2, user.getFailedLoginAttempts());
    }

    @Test
    void login_rejectsDisabledUser_withoutCheckingPassword()
    {
        LoginRequest loginRequest = new LoginRequest(user.getUsername(), "secret");

        user.setStatus(UserStatus.disabled);
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        assertThrows(
                AccountDisabledException.class,
                () -> authService.login(loginRequest));
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void login_rejectsLockedUser_evenWithCorrectPassword()
    {
        LoginRequest loginRequest = new LoginRequest(user.getUsername(), "secret");
        user.setLockedUntil(NOW.plusMinutes(5));
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));

        assertThrows(
                AccountLockedException.class,
                () -> authService.login(loginRequest));

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void login_locksAccountFor15Minutes_onFifthWrongPassword()
    {
        LoginRequest loginRequest = new LoginRequest(user.getUsername(), "wrong");
        user.setFailedLoginAttempts(4);
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash()))
                .thenReturn(false);

        assertThrows(
                AccountLockedException.class,
                () -> authService.login(loginRequest));
        assertEquals(5, user.getFailedLoginAttempts());
        System.out.println("Min : " + user.getLockedUntil());
        System.out.println("Min Plus : " + NOW.plusMinutes(15));
        assertEquals(NOW.plusMinutes(15), user.getLockedUntil());
    }

    @Test
    void login_allowsUser_whenLockHasExpired()
    {
        LoginRequest loginRequest = new LoginRequest(user.getUsername(), "secret");

        user.setLockedUntil(NOW.minusMinutes(1));
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", user.getPasswordHash()))
            .thenReturn(true);
        when(jwtTokenService.generateToken(user))
                .thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user))
                .thenReturn("raw-refresh-token");

        LoginResponse result = authService.login(loginRequest);

        assertEquals(result, loginResponse);
        assertEquals(null, user.getLockedUntil());
        assertEquals(0, user.getFailedLoginAttempts());
    }

    @Test
    void refresh_shouldReturnRefreshToken()
    {
        when(refreshTokenService.consumeRefreshToken(refreshRequest.refreshToken()))
                .thenReturn(user);

        when(jwtTokenService.generateToken(user))
                .thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user))
                .thenReturn("raw-refresh-token");

        LoginResponse result = authService.refresh(refreshRequest);

        assertEquals(result, loginResponse);
    }

    @Test
    void logout_shouldLogout()
    {
        authService.logout(refreshRequest);
        verify(refreshTokenService).revokeRefreshToken("raw-refresh-token");
    }

    private User activeUser() {
        return User.builder()
                .username("admin")
                .passwordHash("$2a$10$hash")
                .status(UserStatus.active)
                .build();
    }
}
