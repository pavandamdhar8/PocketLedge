package com.spendwise.service;

import com.spendwise.dto.auth.LoginRequest;
import com.spendwise.dto.auth.LoginResponse;
import com.spendwise.dto.auth.RegisterRequest;
import com.spendwise.dto.user.ChangePasswordRequest;
import com.spendwise.dto.user.UpdateProfileRequest;
import com.spendwise.dto.user.UserResponse;

public interface AuthService {

    LoginResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    UserResponse getCurrentUser(Long userId);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);
}
