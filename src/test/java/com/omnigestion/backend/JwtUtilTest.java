package com.omnigestion.backend;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private static final String SECRET = "test-secret-key-with-at-least-32-bytes!!";

    @Test
    void rejectsSecretShorterThan32Bytes() {
        // Act & Assert
        assertThrows(IllegalStateException.class, () -> new JwtUtil("too-short"));
    }

    @Test
    void blankSecretUsesRandomKeyThatValidatesItsOwnTokens() {
        // Arrange
        JwtUtil jwtUtil = new JwtUtil(" ");

        // Act
        String token = jwtUtil.generateToken(7L, "test.user");

        // Assert
        assertTrue(jwtUtil.isTokenValid(token));
        assertEquals(7L, jwtUtil.extractUserId(token));
    }

    @Test
    void randomKeysDifferBetweenInstances() {
        // Arrange
        String token = new JwtUtil("").generateToken(7L, "test.user");

        // Act
        boolean valid = new JwtUtil("").isTokenValid(token);

        // Assert
        assertFalse(valid);
    }

    @Test
    void generatedTokenIsValidAndCarriesUserId() {
        // Arrange
        JwtUtil jwtUtil = new JwtUtil(SECRET);

        // Act
        String token = jwtUtil.generateToken(7L, "test.user");

        // Assert
        assertTrue(jwtUtil.isTokenValid(token));
        assertEquals(7L, jwtUtil.extractUserId(token));
    }

    @Test
    void tokenSignedWithAnotherSecretIsInvalid() {
        // Arrange
        String token = new JwtUtil(SECRET).generateToken(7L, "test.user");

        // Act
        boolean valid = new JwtUtil(SECRET + "-other").isTokenValid(token);

        // Assert
        assertFalse(valid);
    }

}
