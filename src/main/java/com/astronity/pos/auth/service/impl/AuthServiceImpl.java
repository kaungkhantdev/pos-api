package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.dto.RefreshRequest;
import com.astronity.pos.common.audit.AuditAction;
import com.astronity.pos.common.audit.AuditLogger;
import com.astronity.pos.user.dto.UserAccountResponse;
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
    /** every sign-in, successful or not, goes to the Activity log (flowchart 12) */
    private final AuditLogger auditLogger;

    // Not @Transactional: a wrong password throws after recordLoginFailure saves the attempt.
    @Override
    public LoginResponse login(LoginRequest request) {
        UserAccountResponse account = userService.findAccount(request.username()).orElse(null);
        if (account == null) {
            auditLogger.record(null, AuditAction.failed_signin, "user", null, request.username(), false,
                    "Unknown username.");
            throw new InvalidCredentialsException();
        }
        LocalDateTime now = LocalDateTime.now(clock);

        if (account.isDisabled()) {
            failedSignIn(account, "Account is disabled.");
            throw new AccountDisabledException();
        }
        if (account.isLockedAt(now)) {
            failedSignIn(account, "Account is locked after too many wrong passwords.");
            throw new AccountLockedException();
        }
        if (!passwordEncoder.matches(request.password(), account.passwordHash())) failedLogin(account, now);

        userService.recordLoginSuccess(account.id(), now);
        auditLogger.record(account.id(), AuditAction.signin, "user", account.id(), account.username(), true,
                "Signed in with password.");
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
        failedSignIn(account, locked
                ? "Wrong password, " + ordinal(attempts) + " attempt in a row. Account locked for "
                  + AppConstants.LOCK_DURATION.toMinutes() + " minutes."
                : "Wrong password, " + ordinal(attempts) + " attempt in a row.");
        throw locked ? new AccountLockedException() : new InvalidCredentialsException();
    }

    private void failedSignIn(UserAccountResponse account, String detail) {
        auditLogger.record(account.id(), AuditAction.failed_signin, "user", account.id(), account.username(), false, detail);
    }

    /** 1st, 2nd, 3rd, 4th … */
    static String ordinal(int n) {
        String suffix = n % 100 >= 11 && n % 100 <= 13 ? "th" : switch (n % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        };
        return n + suffix;
    }
}
