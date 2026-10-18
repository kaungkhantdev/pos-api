package com.astronity.pos.auth.controller;

import com.astronity.pos.auth.dto.LoginRequest;
import com.astronity.pos.auth.dto.LoginResponse;
import com.astronity.pos.auth.service.AuthService;
import com.astronity.pos.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private AuthService authService;

    @GetMapping()
    public ApiResponse<LoginResponse> loginTest()
    {
        return ApiResponse.ok(new LoginResponse(
                "Hello World",
                "Ok")
        );
    }

}
