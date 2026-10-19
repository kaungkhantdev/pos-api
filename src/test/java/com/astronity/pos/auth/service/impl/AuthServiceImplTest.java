package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.entity.User;
import com.astronity.pos.auth.enums.UserStatus;
import com.astronity.pos.auth.exception.AccountDisabledException;
import com.astronity.pos.auth.exception.AccountLockedException;
import com.astronity.pos.auth.exception.InvalidCredentialsException;
import com.astronity.pos.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;


import java.time.*;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {
    private static final Clock clock = Clock.fixed(
            Instant.parse("2026-10-19T08:00:00Z"),
            ZoneOffset.UTC);
    private static final LocalDateTime now = LocalDateTime.now(clock);

    @Mock
    UserRepository userRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    AuthServiceImpl authService;
    User user;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userRepository, passwordEncoder, clock);
        user = activeUser();
    }

    @Test
    void login_rejectsUnknownUsername()
    {
        when(userRepository.findByUsername("nobody"))
                .thenReturn(Optional.empty());
        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login("nobody", "secret")
        );
    }

    @Test
    void login_rejectsWrongPassword_andCountsTheAttempt()
    {
        User user = activeUser();
        user.setFailedLoginAttempts(1);

        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash()))
                .thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(user.getUsername(), "wrong")
        );

        assertEquals(2, user.getFailedLoginAttempts());
    }

    @Test
    void login_rejectsDisabledUser_withoutCheckingPassword()
    {
        user.setStatus(UserStatus.disabled);
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        assertThrows(
                AccountDisabledException.class,
                () -> authService.login(user.getUsername(), "secret"));
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void login_rejectsLockedUser_evenWithCorrectPassword()
    {
        user.setLockedUntil(now.plusMinutes(5));
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));

        assertThrows(
                AccountLockedException.class,
                () -> authService.login(user.getUsername(), "secret"));

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void login_locksAccountFor15Minutes_onFifthWrongPassword()
    {
        user.setFailedLoginAttempts(4);
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash()))
                .thenReturn(false);

        assertThrows(
                AccountLockedException.class,
                () -> authService.login(user.getUsername(), "wrong"));
        assertEquals(5, user.getFailedLoginAttempts());
        System.out.println("Min : " + user.getLockedUntil());
        System.out.println("Min Plus : " + now.plusMinutes(15));
        assertEquals(now.plusMinutes(15), user.getLockedUntil());
    }

    @Test
    void login_allowsUser_whenLockHasExpired()
    {
        user.setLockedUntil(now.minusMinutes(1));
        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", user.getPasswordHash()))
            .thenReturn(true);

        assertEquals(authService.login(user.getUsername(), "secret"), user.getUsername());
        assertEquals(null, user.getLockedUntil());
        assertEquals(0, user.getFailedLoginAttempts());
    }

    private User activeUser() {
        User user = BeanUtils.instantiateClass(User.class);
        user.setUsername("admin");
        user.setPasswordHash("$2a$10$hash");
        user.setStatus(UserStatus.active);
        return user;
    }
}
