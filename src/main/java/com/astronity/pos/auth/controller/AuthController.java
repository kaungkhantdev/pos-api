package com.astronity.pos.auth.controller;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.service.AuthService;
import com.astronity.pos.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/{version}/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    // Target URL: GET /api/v1/auth
    @GetMapping(version = "v1")
    public ApiResponse<LoginResponse> loginTestV1() {
        return ApiResponse.ok(new LoginResponse("Hello World from V1"));
    }

    // Target URL: GET /api/v2/auth (Example of a newer version)
    @GetMapping(version = "v2")
    public ApiResponse<LoginResponse> loginTestV2() {
        return ApiResponse.ok(new LoginResponse("Hello World from V2"));
    }

    // Target URL: POST /api/v1/auth/login
    @PostMapping(path = "/login", version = "v1")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        String token = authService.login(loginRequest.username(), loginRequest.password());
        return ApiResponse.ok(new LoginResponse(token));
    }
}
