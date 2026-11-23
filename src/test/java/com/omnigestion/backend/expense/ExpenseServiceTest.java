package com.omnigestion.backend.expense;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private ExpenseService expenseService;

    @Test
    void shouldNormalizeCategoryToLowercase() {
        // Arrange
        ExpenseDTO dto = new ExpenseDTO();
        dto.setAmount(8000.0);
        dto.setDate("2026-09-07");
        dto.setCategory("NAFTA");
        when(expenseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);

        // Act
        expenseService.createExpense(dto);

        // Assert
        verify(expenseRepository).save(captor.capture());
        assertEquals("nafta", captor.getValue().getCategory());
    }

    @Test
    void suggestShouldReturnPrefixAndTypoMatchesButNotTheSameCategory() {
        // Arrange
        when(expenseRepository.findDistinctCategories()).thenReturn(List.of("nafta", "insumos", "peajes", "naftas"));

        // Act
        List<String> fromPrefix = expenseService.suggestSimilarCategories("Naf");
        List<String> fromTypo = expenseService.suggestSimilarCategories("peajez");
        List<String> exact = expenseService.suggestSimilarCategories("insumos");

        // Assert
        assertEquals(List.of("nafta", "naftas"), fromPrefix);
        assertEquals(List.of("peajes"), fromTypo);
        assertEquals(List.of(), exact);
    }

    @Test
    void suggestWithBlankInputShouldReturnNothing() {
        assertEquals(List.of(), expenseService.suggestSimilarCategories("  "));
        verify(expenseRepository, never()).findDistinctCategories();
    }

    @Test
    void filterWithInvalidDateShouldFailAsBadRequest() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expenseService.filterExpenses(null, "abc", null));

        // Assert: IllegalArgumentException is mapped to 400 by GlobalExceptionHandler
        assertEquals("Fecha inválida: abc (formato AAAA-MM-DD)", ex.getMessage());
        verify(expenseRepository, never()).findAll();
    }

    @Test
    void deleteShouldDeactivateAndSaveReason() {
        // Arrange
        Expense expense = expense(1L, true);
        when(expenseRepository.findById(1L)).thenReturn(Optional.of(expense));

        // Act
        expenseService.deleteExpense(1L, "Carga duplicada");

        // Assert
        verify(expenseRepository).save(expense);
        assertFalse(expense.getActive());
        assertEquals("Carga duplicada", expense.getDeleteReason());
    }

    @Test
    void deleteWithBlankReasonShouldFail() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expenseService.deleteExpense(1L, "  "));

        // Assert
        assertEquals("Debe indicar el motivo de la eliminación", ex.getMessage());
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void deleteAlreadyDeletedExpenseShouldFail() {
        // Arrange
        when(expenseRepository.findById(1L)).thenReturn(Optional.of(expense(1L, false)));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expenseService.deleteExpense(1L, "Carga duplicada"));

        // Assert
        assertEquals("El gasto ya fue eliminado", ex.getMessage());
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void filterShouldExcludeDeletedExpenses() {
        // Arrange
        when(expenseRepository.findAll()).thenReturn(List.of(expense(1L, true), expense(2L, false)));

        // Act
        List<ExpenseDTO> result = expenseService.filterExpenses(null, null, null);

        // Assert
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    void totalsShouldGroupActiveExpensesByCategoryWithinPeriod() {
        // Arrange
        Expense lunch = expense(2L, true);
        lunch.setCategory("almuerzo");
        Expense outOfPeriod = expense(3L, true);
        outOfPeriod.setDate(LocalDate.of(2026, 8, 31));
        when(expenseRepository.findAll()).thenReturn(List.of(
                expense(1L, true), expense(4L, true), lunch, outOfPeriod, expense(5L, false)));

        // Act
        Map<String, Double> result = expenseService.getTotalsByCategory("2026-09-01", "2026-09-30");

        // Assert
        assertEquals(Map.of("almuerzo", 1000.0, "nafta", 2000.0), result);
    }

    private Expense expense(Long id, boolean active) {
        Expense expense = new Expense();
        expense.setId(id);
        expense.setAmount(1000.0);
        expense.setDate(LocalDate.of(2026, 9, 7));
        expense.setCategory("nafta");
        expense.setActive(active);
        return expense;
    }

}
