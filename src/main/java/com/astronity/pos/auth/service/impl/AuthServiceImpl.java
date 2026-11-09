package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.dto.RefreshRequest;
import com.astronity.pos.user.dto.UserAccountResponse;
import com.astronity.pos.user.entity.User;
import com.astronity.pos.user.enums.UserStatus;
import com.astronity.pos.auth.exception.AccountDisabledException;
import com.astronity.pos.auth.exception.AccountLockedException;
import com.astronity.pos.auth.exception.InvalidCredentialsException;
import com.astronity.pos.auth.service.AuthService;
import com.astronity.pos.auth.service.JwtTokenService;
import com.astronity.pos.auth.service.RefreshTokenService;
import com.astronity.pos.common.constant.AppConstants;
import com.astronity.pos.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserService userService;            // was UserRepository
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final Clock clock;

    // Not @Transactional: a wrong password throws after recordLoginFailure saves the attempt.
    @Override
    public LoginResponse login(LoginRequest request) {
        UserAccountResponse account = userService.findAccount(request.username())
                .orElseThrow(InvalidCredentialsException::new);
        LocalDateTime now = LocalDateTime.now(clock);

        if (account.isDisabled()) throw new AccountDisabledException();
        if (account.isLockedAt(now)) throw new AccountLockedException();
        if (!passwordEncoder.matches(request.password(), account.passwordHash())) failedLogin(account, now);

        userService.recordLoginSuccess(account.id(), now);
        return issueTokens(account);
    }

    @Override
    public LoginResponse refresh(RefreshRequest request) {
        Long userId = refreshTokenService.consumeRefreshToken(request.refreshToken());
        UserAccountResponse account = userService.getAccount(userId);
        if (account.isDisabled()) throw new AccountDisabledException();
        return issueTokens(account);
    }

    @Override
    public void logout(RefreshRequest request) {
        refreshTokenService.revokeRefreshToken(request.refreshToken());
    }

    private LoginResponse issueTokens(UserAccountResponse account) {
        return new LoginResponse(
                jwtTokenService.generateToken(account),
                refreshTokenService.createRefreshToken(account.id()));
    }

    private void failedLogin(UserAccountResponse account, LocalDateTime now) {
        int attempts = account.failedLoginAttempts() + 1;
        boolean locked = attempts >= AppConstants.MAX_FAILED_ATTEMPTS;
        userService.recordLoginFailure(account.id(), attempts, locked ? now.plus(AppConstants.LOCK_DURATION) : null);
        throw locked ? new AccountLockedException() : new InvalidCredentialsException();
    }
}
