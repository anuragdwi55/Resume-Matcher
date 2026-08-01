package com.jobmatch.security;

import com.jobmatch.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        // base64("this-is-a-dev-only-jwt-secret-key-32bytes!")
        props.setSecret("dGhpcy1pcy1hLWRldi1vbmx5LWp3dC1zZWNyZXQta2V5LTMyYnl0ZXMh");
        props.setExpirationMs(3_600_000L);
        jwtService = new JwtService(props);
    }

    @Test
    void generateAndValidateToken() {
        String token = jwtService.generateToken(42L, "alice@example.com");

        assertEquals("alice@example.com", jwtService.extractEmail(token));
        assertEquals(42L, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token, "alice@example.com"));
        assertFalse(jwtService.isTokenValid(token, "bob@example.com"));
    }
}
