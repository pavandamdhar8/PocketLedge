package com.spendwise.service.impl;

import com.spendwise.dto.auth.LoginRequest;
import com.spendwise.dto.auth.LoginResponse;
import com.spendwise.dto.auth.RegisterRequest;
import com.spendwise.entity.User;
import com.spendwise.enums.Role;
import com.spendwise.exception.DuplicateEmailException;
import com.spendwise.exception.InvalidOperationException;
import com.spendwise.repository.UserRepository;
import com.spendwise.security.CustomUserDetails;
import com.spendwise.security.JwtTokenProvider;
import com.spendwise.service.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private AuthServiceImpl authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(1L)
                .name("Aarav Sharma")
                .email("aarav@example.com")
                .password("$2a$10$encodedHash")
                .role(Role.USER)
                .build();
    }

    @Test
    void register_Success_EncodesPasswordSeedsCategoriesAndReturnsJwt() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Aarav Sharma")
                .email("Aarav@Example.com")
                .password("Secret@123")
                .confirmPassword("Secret@123")
                .build();

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret@123")).thenReturn("$2a$10$encodedHash");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(jwtTokenProvider.generateToken(any(CustomUserDetails.class))).thenReturn("jwt-token");
        when(jwtTokenProvider.getJwtExpirationMs()).thenReturn(86400000L);

        LoginResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("jwt-token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals("aarav@example.com", response.getUser().getEmail());
        verify(categoryService).seedDefaultCategoriesForUser(sampleUser);
        verify(passwordEncoder).encode("Secret@123");
    }

    @Test
    void register_PasswordMismatch_ThrowsInvalidOperationException() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Aarav")
                .email("aarav@example.com")
                .password("Secret@123")
                .confirmPassword("Different@123")
                .build();

        assertThrows(InvalidOperationException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_DuplicateEmail_ThrowsDuplicateEmailException() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Aarav")
                .email("aarav@example.com")
                .password("Secret@123")
                .confirmPassword("Secret@123")
                .build();

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_Success_ReturnsJwtToken() {
        LoginRequest request = new LoginRequest("aarav@example.com", "Secret@123");
        CustomUserDetails principal = new CustomUserDetails(sampleUser);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(jwtTokenProvider.generateToken(principal)).thenReturn("jwt-login-token");
        when(jwtTokenProvider.getJwtExpirationMs()).thenReturn(86400000L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));

        LoginResponse response = authService.login(request);

        assertEquals("jwt-login-token", response.getToken());
        assertEquals("Aarav Sharma", response.getUser().getName());
    }

    @Test
    void login_InvalidCredentials_PropagatesBadCredentialsException() {
        LoginRequest request = new LoginRequest("aarav@example.com", "WrongPass");
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
    }
}
