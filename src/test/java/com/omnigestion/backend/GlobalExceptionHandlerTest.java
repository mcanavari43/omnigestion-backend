package com.omnigestion.backend;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void invalidCredentialsShouldMapTo401() {
        // Act
        ResponseEntity<Map<String, String>> response =
                handler.handleInvalidCredentials(new InvalidCredentialsException("Credenciales inválidas"));

        // Assert
        assertEquals(401, response.getStatusCode().value());
        assertEquals("Credenciales inválidas", response.getBody().get("message"));
    }

    @Test
    void maxUploadSizeShouldMapTo400() {
        // Act
        ResponseEntity<Map<String, String>> response =
                handler.handleMaxUploadSize(new MaxUploadSizeExceededException(10 * 1024 * 1024));

        // Assert
        assertEquals(400, response.getStatusCode().value());
        assertEquals("La imagen supera el tamaño máximo permitido (10 MB)", response.getBody().get("message"));
    }

}
