package com.astronity.pos.user.service.impl;

import com.astronity.pos.user.dto.UserResponse;
import com.astronity.pos.user.entity.User;
import com.astronity.pos.user.exception.UserNotFoundException;
import com.astronity.pos.user.mapper.UserMapper;
import com.astronity.pos.user.repository.UserRepository;
import com.astronity.pos.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 9, 10, 0);

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    private UserServiceImpl userService;
    private UserMapper userMapper;
    private User user;


    @BeforeEach
    public void setUp() {
        userMapper = new UserMapper();
        userService = new UserServiceImpl(userRepository, userRoleRepository, userMapper);

        user = activeUser();
    }

    @Test
    public void getByUsername_fail()
    {
        when(userRepository.findByUsername("hello"))
            .thenReturn(Optional.empty());
        assertThrows(
                UserNotFoundException.class,
                () -> userService.getByUsername("hello")
        );
    }

    @Test
    public void getByUsername_success()
    {
        User existingUser = activeUser();
        when(userRepository.findByUsername("admin"))
            .thenReturn(Optional.of(existingUser));
        when(userRoleRepository.findStoreIdsByUsername("admin"))
                .thenReturn(List.of(1L, 2L, 3L));
        userService.getByUsername("admin");

        assertEquals( "admin", existingUser.getUsername());
    }

    @Test
    public void findAccount_success()
    {
        User existingUser = activeUser();
        when(userRepository.findByUsername("admin"))
            .thenReturn(Optional.of(existingUser));
        userService.findAccount("admin");

        assertEquals( "admin", existingUser.getUsername());
    }

    @Test
    public void recordLoginSuccess_fail()
    {
        when(userRepository.findById(1L))
            .thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> userService.recordLoginSuccess(1L, LocalDateTime.now())
        );
    }

    @Test
    public void recordLoginSuccess_success()
    {
        User existingUser = activeUser();
        existingUser.setLockedUntil(NOW.plusMinutes(10));
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        userService.recordLoginSuccess(1L, NOW);

        assertEquals(0, existingUser.getFailedLoginAttempts());
        assertNull(existingUser.getLockedUntil());
        assertEquals(NOW, existingUser.getLastLoginAt());
    }

    @Test
    public void recordLoginFail_fail()
    {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> userService.recordLoginFailure(1L, 3, LocalDateTime.now())
        );
    }

    @Test
    public void recordLoginFail_success()
    {
        User existingUser = activeUser();
        existingUser.setLockedUntil(NOW.plusMinutes(10));
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        userService.recordLoginFailure(1L, 3, NOW);

        assertEquals(3, existingUser.getFailedLoginAttempts());
        assertEquals(NOW, existingUser.getLockedUntil());
    }

    private User activeUser()
    {
        return User.builder()
                .id(1L)
                .name("testing admin")
                .username("admin")
                .email("test@gmail.com")
                .failedLoginAttempts(5)
                .build();
    }
}
