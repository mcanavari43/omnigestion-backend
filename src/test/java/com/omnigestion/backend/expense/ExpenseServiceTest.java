package com.omnigestion.backend.expense;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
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
        ExpenseDTO dto = new ExpenseDTO();
        dto.setAmount(8000.0);
        dto.setDate("2026-09-07");
        dto.setCategory("NAFTA");

        when(expenseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);

        expenseService.createExpense(dto);

        verify(expenseRepository).save(captor.capture());
        assertEquals("nafta", captor.getValue().getCategory());
    }

}