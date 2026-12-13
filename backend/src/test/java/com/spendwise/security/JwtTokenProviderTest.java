package com.spendwise.security;

import com.spendwise.entity.User;
import com.spendwise.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(
                "test-secret-key-at-least-32-characters-long-12345",
                3600000L
        );
        jwtTokenProvider.init();
    }

    @Test
    void generateAndValidateToken_Success() {
        User user = User.builder()
                .id(1L)
                .name("Test User")
                .email("test@spendwise.app")
                .password("encoded")
                .role(Role.USER)
                .build();
        CustomUserDetails details = new CustomUserDetails(user);

        String token = jwtTokenProvider.generateToken(details);

        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));
        assertEquals("test@spendwise.app", jwtTokenProvider.extractEmail(token));
    }

    @Test
    void validateToken_TamperedToken_ReturnsFalse() {
        assertFalse(jwtTokenProvider.validateToken("invalid.jwt.token"));
    }
}
