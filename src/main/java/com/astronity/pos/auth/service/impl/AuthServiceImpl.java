package com.astronity.pos.auth.service.impl;

import com.astronity.pos.auth.entity.User;
import com.astronity.pos.auth.enums.UserStatus;
import com.astronity.pos.auth.exception.AccountDisabledException;
import com.astronity.pos.auth.exception.InvalidCredentialsException;
import com.astronity.pos.auth.repository.UserRepository;
import com.astronity.pos.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public User login(String username, String password)
    {
        User user = userRepository.findByUsername(username)
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getStatus() == UserStatus.disabled) throw new AccountDisabledException();
        if (!passwordEncoder.matches(password, user.getPasswordHash()))
            failedLogin(user);

        return user;
    }

    private void failedLogin(User user) throws InvalidCredentialsException
    {
        user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
        userRepository.save(user);
        throw new InvalidCredentialsException();
    }

}
