package com.astronity.pos.user.service.impl;

import com.astronity.pos.user.dto.UserAccountResponse;
import com.astronity.pos.user.dto.UserResponse;
import com.astronity.pos.user.entity.User;
import com.astronity.pos.user.exception.UserNotFoundException;
import com.astronity.pos.user.mapper.UserMapper;
import com.astronity.pos.user.repository.UserRepository;
import com.astronity.pos.user.repository.UserRoleRepository;
import com.astronity.pos.user.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserMapper userMapper;

    @Override
    public UserResponse getByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(UserNotFoundException::new);
        Long  storeId = userRoleRepository.findStoreIdsByUsername(username)
                .stream()
                .findFirst()
                .orElseThrow(UserNotFoundException::new);
        return userMapper.toUserResponse(user, storeId);
    }

    @Override
    public Optional<UserAccountResponse> findAccount(String username) {
        return userRepository.findByUsername(username)
                .map(userMapper::toUserAccountResponse);
    }

    @Override
    public UserAccountResponse getAccount(Long userId) {
        return userRepository.findById(userId)
                .map(userMapper::toUserAccountResponse)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    @Transactional
    public void recordLoginSuccess(Long userId, LocalDateTime at) {
        User user = load(userId);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(at);
    }


    @Override
    @Transactional
    public void recordLoginFailure(Long userId, int failedAttempts, LocalDateTime lockedUntil) {
        User user = load(userId);
        user.setFailedLoginAttempts(failedAttempts);
        user.setLockedUntil(lockedUntil);
    }


    private User load(Long userId) {
        return userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
    }
}
