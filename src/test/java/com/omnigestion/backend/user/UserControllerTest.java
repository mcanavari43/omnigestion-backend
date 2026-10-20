package com.omnigestion.backend.user;

import com.omnigestion.backend.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    @Test
    void createUserByNonOwnerShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/users");
        request.setAttribute("userId", 2L);
        when(userService.isOwner(2L)).thenReturn(false);
        Map<String, String> body = Map.of("name", "Other", "username", "other", "password", "secret123");

        // Act
        assertThrows(ForbiddenException.class, () -> userController.createUser(body, request));

        // Assert
        verify(userService, never()).createUser(any(UserDTO.class), anyString());
    }

    @Test
    void ownerShouldNotDeactivateThemselves() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/users/1/status");
        request.setAttribute("userId", 1L);
        when(userService.isOwner(1L)).thenReturn(true);

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userController.toggleActive(1L, false, request));

        // Assert
        assertEquals("No puede desactivar su propio usuario", ex.getMessage());
        verify(userService, never()).toggleActive(anyLong(), anyBoolean());
    }

    @Test
    void ownerShouldNotDeleteThemselves() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/users/1");
        request.setAttribute("userId", 1L);
        when(userService.isOwner(1L)).thenReturn(true);

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userController.deleteUser(1L, "reason", request));

        // Assert
        assertEquals("No puede eliminar su propio usuario", ex.getMessage());
        verify(userService, never()).deleteUser(anyLong(), anyString());
    }

}
