package com.astronity.pos.auth.service;

import com.astronity.pos.auth.entity.User;
import com.astronity.pos.auth.exception.InvalidCredentialsException;

public interface AuthService {
    // void register();
    User login(String username, String password) throws InvalidCredentialsException;
    // void logout(String token);
    // void forgotPassword(String token, String email);
    // void resetPassword(String token, String email);
}
