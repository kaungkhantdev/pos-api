package com.astronity.pos.auth.controller;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.dto.RefreshRequest;
import com.astronity.pos.auth.service.AuthService;
import com.astronity.pos.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/auth", version = "v1")   // every method here is v1
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping                                     // GET /api/v1/auth
    public ApiResponse<LoginResponse> loginTestV1() {
        return ApiResponse.ok(new LoginResponse("Hello World from V1", "test"));
    }

    @GetMapping(version = "v2")                     // GET /api/v2/auth (the method's version replaces the class's)
    public ApiResponse<LoginResponse> loginTestV2() {
        return ApiResponse.ok(new LoginResponse("Hello World from V2", "test"));
    }

    @PostMapping("/login")                          // POST /api/v1/auth/login
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        return ApiResponse.ok(authService.login(loginRequest));
    }

    @PostMapping("/refresh")                        // POST /api/v1/auth/refresh
    public ApiResponse<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request));
    }

    @PostMapping("/logout")                         // POST /api/v1/auth/logout
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request);
        return ApiResponse.ok();
    }
}