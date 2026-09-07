package com.omnigestion.backend.expense;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    @Autowired
    private ExpenseService expenseService;

    @GetMapping
    public List<ExpenseDTO> listExpenses() {
        return expenseService.listExpenses();
    }

    @PostMapping
    public ExpenseDTO createExpense(@RequestBody ExpenseDTO dto) {
        return expenseService.createExpense(dto);
    }

    @PutMapping("/{id}")
    public ExpenseDTO updateExpense(@PathVariable Long id, @RequestBody ExpenseDTO dto) {
        return expenseService.updateExpense(id, dto);
    }

    @DeleteMapping("/{id}")
    public void deleteExpense(@PathVariable Long id, @RequestParam String reason) {
        expenseService.deleteExpense(id, reason);
    }

    @GetMapping("/categories/suggest")
    public List<String> suggestCategories(@RequestParam String q) {
        return expenseService.suggestSimilarCategories(q);
    }

    @GetMapping
    public List<ExpenseDTO> getAllExpenses(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate) {
        return expenseService.filterExpenses(category, fromDate, toDate);
    }

    @GetMapping("/summary")
    public Map<String, Double> getSummary() {
        return expenseService.getTotalsByCategory();
    }

}
