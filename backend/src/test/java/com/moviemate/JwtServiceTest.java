package com.moviemate;

import com.moviemate.config.JwtService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "test-secret-key-at-least-32-characters-long!", 2, "mm_token", false
    );

    @Test
    void generatesAndValidatesValidToken() {
        String token = jwtService.generateToken(42L, "alice@moviemate.local", List.of("ROLE_USER", "ROLE_ADMIN"));
        Optional<JwtService.JwtClaims> parsed = jwtService.validateAndParse(token);

        assertTrue(parsed.isPresent());
        assertEquals(42L, parsed.get().userId());
        assertEquals("alice@moviemate.local", parsed.get().email());
        assertEquals(List.of("ROLE_USER", "ROLE_ADMIN"), parsed.get().roles());
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateToken(42L, "alice@moviemate.local", List.of("ROLE_USER"));
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertTrue(jwtService.validateAndParse(tampered).isEmpty());
    }
}
