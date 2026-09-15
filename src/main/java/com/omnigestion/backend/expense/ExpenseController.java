package com.omnigestion.backend.expense;

import com.omnigestion.backend.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private UserService userService;

    @GetMapping
    public List<ExpenseDTO> getAllExpenses(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestHeader("X-User-Id") Long userId) {
        if (!userService.hasPermission(userId, "expense.view")) {
            throw new RuntimeException("No tiene permiso para ver gastos");
        }
        return expenseService.filterExpenses(category, fromDate, toDate);
    }

    @PostMapping
    public ExpenseDTO createExpense(@RequestBody ExpenseDTO dto, @RequestHeader("X-User-Id") Long userId) {
        if (!userService.hasPermission(userId, "expense.create")) {
            throw new RuntimeException("No tiene permiso para registrar gastos");
        }
        return expenseService.createExpense(dto);
    }

}