package com.omnigestion.backend.user;

import com.omnigestion.backend.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModuleConfigControllerTest {

    @Mock
    private ModuleConfigService moduleConfigService;

    @Mock
    private UserService userService;

    @InjectMocks
    private ModuleConfigController moduleConfigController;

    @Test
    void toggleModuleByNonOwnerShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", 2L);
        when(userService.isOwner(2L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> moduleConfigController.toggleModule("pos", false, request));

        // Assert
        verify(moduleConfigService, never()).toggleModule(anyString(), anyBoolean());
    }

}
