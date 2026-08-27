package com.poultrysaas.auth.controller;

import com.poultrysaas.auth.dto.LoginRequest;
import com.poultrysaas.auth.dto.LoginResponse;
import com.poultrysaas.auth.dto.MeResponse;
import com.poultrysaas.auth.service.AuthService;
import com.poultrysaas.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                            HttpServletRequest httpRequest) {
        return ApiResponse.ok("Login successful", authService.login(request, httpRequest));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<MeResponse> me() {
        return ApiResponse.ok(authService.me());
    }

    @org.springframework.web.bind.annotation.PutMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> changePassword(@Valid @RequestBody com.poultrysaas.auth.dto.ChangePasswordRequest request) {
        authService.changePassword(request);
        return ApiResponse.ok("Password changed successfully", null);
    }
}
