package com.spendwise.controller;

import com.spendwise.dto.auth.ApiMessageResponse;
import com.spendwise.dto.auth.LoginRequest;
import com.spendwise.dto.auth.LoginResponse;
import com.spendwise.dto.auth.RegisterRequest;
import com.spendwise.dto.user.ChangePasswordRequest;
import com.spendwise.dto.user.UpdateProfileRequest;
import com.spendwise.dto.user.UserResponse;
import com.spendwise.security.SecurityUtils;
import com.spendwise.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SecurityUtils securityUtils;

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiMessageResponse> logout() {
        return ResponseEntity.ok(new ApiMessageResponse("Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser() {
        return ResponseEntity.ok(authService.getCurrentUser(securityUtils.getCurrentUserId()));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(authService.updateProfile(securityUtils.getCurrentUserId(), request));
    }

    @PutMapping("/password")
    public ResponseEntity<ApiMessageResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(securityUtils.getCurrentUserId(), request);
        return ResponseEntity.ok(new ApiMessageResponse("Password updated successfully"));
    }
}
