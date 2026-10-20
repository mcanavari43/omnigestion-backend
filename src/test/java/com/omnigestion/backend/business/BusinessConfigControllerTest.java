package com.omnigestion.backend.business;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessConfigControllerTest {

    @Mock
    private BusinessConfigService businessConfigService;

    @Mock
    private UserService userService;

    @InjectMocks
    private BusinessConfigController businessConfigController;

    @Test
    void updateByNonOwnerShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = requestFrom(2L);
        when(userService.isOwner(2L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class,
                () -> businessConfigController.updateConfig(new BusinessConfigDTO(), request));

        // Assert
        verify(businessConfigService, never()).updateConfig(any(BusinessConfigDTO.class));
    }

    @Test
    void updateByOwnerShouldSucceed() {
        // Arrange
        MockHttpServletRequest request = requestFrom(1L);
        BusinessConfigDTO dto = new BusinessConfigDTO();
        when(userService.isOwner(1L)).thenReturn(true);
        when(businessConfigService.updateConfig(dto)).thenReturn(dto);

        // Act
        BusinessConfigDTO result = businessConfigController.updateConfig(dto, request);

        // Assert
        assertSame(dto, result);
    }

    private MockHttpServletRequest requestFrom(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", userId);
        return request;
    }

}
