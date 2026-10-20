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
        assertThrows(IllegalStateException.class, () -> new JwtUtil("too-short"));
    }

    @Test
    void generatedTokenIsValidAndCarriesUserId() {
        JwtUtil jwtUtil = new JwtUtil(SECRET);
        String token = jwtUtil.generateToken(7L, "test.user");

        assertTrue(jwtUtil.isTokenValid(token));
        assertEquals(7L, jwtUtil.extractUserId(token));
    }

    @Test
    void tokenSignedWithAnotherSecretIsInvalid() {
        String token = new JwtUtil(SECRET).generateToken(7L, "test.user");

        assertFalse(new JwtUtil(SECRET + "-other").isTokenValid(token));
    }

}
