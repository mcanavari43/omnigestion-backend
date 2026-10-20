package com.omnigestion.backend.user;

import com.omnigestion.backend.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActionControllerTest {

    @Mock
    private ActionService actionService;

    @Mock
    private UserService userService;

    @InjectMocks
    private ActionController actionController;

    @Test
    void listActionsByNonOwnerShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.isOwner(2L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> actionController.getAllActions(request));

        // Assert
        verify(actionService, never()).listActions();
    }

    @Test
    void createActionByNonOwnerShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.isOwner(2L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> actionController.createAction(new ActionDTO(), request));

        // Assert
        verify(actionService, never()).createAction(any(ActionDTO.class));
    }

    private MockHttpServletRequest requestFrom(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", userId);
        return request;
    }

}
