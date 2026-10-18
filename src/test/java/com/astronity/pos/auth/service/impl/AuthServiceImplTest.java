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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;


import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {
    private static final Clock clock = Clock.fixed(Instant.now(), ZoneId.systemDefault());
    private static final LocalDateTime now = LocalDateTime.now();

    @Mock
    UserRepository userRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    AuthServiceImpl authService;
    User user;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userRepository, passwordEncoder);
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

        when(userRepository.findByUsername(user.getUserName()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash()))
                .thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(user.getUserName(), "wrong")
        );

        assertEquals(2, user.getFailedLoginAttempts());
    }

    @Test
    void login_rejectsDisabledUser_withoutCheckingPassword()
    {
        user.setStatus(UserStatus.disabled);
        when(userRepository.findByUsername(user.getUserName()))
                .thenReturn(Optional.of(user));
        assertThrows(
                AccountDisabledException.class,
                () -> authService.login(user.getUserName(), "secret"));
    }


    private User activeUser() {
        User user = BeanUtils.instantiateClass(User.class);
        user.setUserName("admin");
        user.setPasswordHash("$2a$10$hash");
        user.setStatus(UserStatus.active);
        return user;
    }
}
