package com.omnigestion.backend.expense;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseControllerTest {

    @Mock
    private ExpenseService expenseService;

    @Mock
    private UserService userService;

    @InjectMocks
    private ExpenseController expenseController;

    @Test
    void deleteExpenseByNonOwnerShouldBeForbidden() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/expenses/1");
        request.setAttribute("userId", 5L);
        when(userService.isOwner(5L)).thenReturn(false);

        // Act
        assertThrows(ForbiddenException.class, () -> expenseController.deleteExpense(1L, "Carga duplicada", request));

        // Assert
        verify(expenseService, never()).deleteExpense(anyLong(), anyString());
    }

    @Test
    void deleteExpenseByOwnerShouldDelegateToService() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/expenses/1");
        request.setAttribute("userId", 1L);
        when(userService.isOwner(1L)).thenReturn(true);

        // Act
        expenseController.deleteExpense(1L, "Carga duplicada", request);

        // Assert
        verify(expenseService).deleteExpense(1L, "Carga duplicada");
    }

}
