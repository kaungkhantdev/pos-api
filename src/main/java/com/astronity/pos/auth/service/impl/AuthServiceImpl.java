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
import com.astronity.pos.auth.service.AuthService;
import com.astronity.pos.auth.service.JwtTokenService;
import com.astronity.pos.auth.service.RefreshTokenService;
import com.astronity.pos.common.constant.AppConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final Clock clock;

    @Override
    public LoginResponse login(LoginRequest loginRequest)
    {
        String username = loginRequest.username();
        String password  = loginRequest.password();

        User user = userRepository.findByUsername(username)
                .orElseThrow(InvalidCredentialsException::new);
        LocalDateTime now = LocalDateTime.now(clock);
        this.checkDisabledLockedAndFailLogin(user, password, now);
        this.unlockAndResetFailedAttempts(user, now);

        return issueTokens(user);
    }

    @Override
    public LoginResponse refresh(RefreshRequest refreshRequest)
    {
        User user = refreshTokenService.consumeRefreshToken(refreshRequest.refreshToken());
        return issueTokens(user);
    };

    @Override
    public void logout(RefreshRequest refreshRequest)
    {
        refreshTokenService.revokeRefreshToken(refreshRequest.refreshToken());
    };

    private LoginResponse issueTokens(User user) {
        return new LoginResponse(
                jwtTokenService.generateToken(user),
                refreshTokenService.createRefreshToken(user)
        );
    }

    private void unlockAndResetFailedAttempts(User user, LocalDateTime now)
    {
        user.setLockedUntil(null);
        user.setFailedLoginAttempts(0);
        user.setLastLoginAt(now);
        userRepository.save(user);
    }

    private void checkDisabledLockedAndFailLogin(User user, String password, LocalDateTime now)
    {
        if (user.getStatus() == UserStatus.disabled)
            throw new AccountDisabledException();

        if (user.getLockedUntil() != null && now.isBefore(user.getLockedUntil()))
            throw new AccountLockedException();

        if (!passwordEncoder.matches(password, user.getPasswordHash()))
            failedLogin(user, now);
    }

    private void failedLogin(User user, LocalDateTime now)
    {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        boolean locked = attempts >= AppConstants.MAX_FAILED_ATTEMPTS;
        if (locked)
            user.setLockedUntil(now.plus(AppConstants.LOCK_DURATION));
        userRepository.save(user);
        throw locked ? new AccountLockedException() : new InvalidCredentialsException();
    }

}
