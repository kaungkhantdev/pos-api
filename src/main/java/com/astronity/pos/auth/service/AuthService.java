package com.astronity.pos.auth.service;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.dto.RefreshRequest;
import com.astronity.pos.auth.entity.User;
import com.astronity.pos.auth.exception.InvalidCredentialsException;

public interface AuthService {
    // void register();
    LoginResponse login(LoginRequest loginRequest);
    LoginResponse refresh(RefreshRequest refreshRequest);
    void logout(RefreshRequest refreshRequest);
    // void logout(String token);
    // void forgotPassword(String token, String email);
    // void resetPassword(String token, String email);
}
