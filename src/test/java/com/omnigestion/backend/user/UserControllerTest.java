package com.omnigestion.backend.user;

import com.omnigestion.backend.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/users");
        request.setAttribute("userId", 2L);
        when(userService.isOwner(2L)).thenReturn(false);

        Map<String, String> body = Map.of("name", "Other", "username", "other", "password", "secret123");

        assertThrows(ForbiddenException.class, () -> userController.createUser(body, request));
        verify(userService, never()).createUser(any(UserDTO.class), anyString());
    }

}
