package com.omnigestion.backend.expense;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "expense.view")) {
            throw new ForbiddenException("No tiene permiso para ver gastos");
        }
        return expenseService.filterExpenses(category, fromDate, toDate);
    }

    @GetMapping("/summary")
    public Map<String, Double> getSummary(
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "expense.view")) {
            throw new ForbiddenException("No tiene permiso para ver gastos");
        }
        return expenseService.getTotalsByCategory(fromDate, toDate);
    }

    // Similar existing categories for the "Otra…" field, to avoid near-duplicates (RF-25).
    @GetMapping("/categories/suggest")
    public List<String> suggestCategories(@RequestParam(defaultValue = "") String q, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "expense.create")) {
            throw new ForbiddenException("No tiene permiso para registrar gastos");
        }
        return expenseService.suggestSimilarCategories(q);
    }

    @PostMapping
    public ExpenseDTO createExpense(@RequestBody ExpenseDTO dto, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "expense.create")) {
            throw new ForbiddenException("No tiene permiso para registrar gastos");
        }
        return expenseService.createExpense(dto);
    }

    @PostMapping("/{id}/receipt")
    public ExpenseDTO uploadReceipt(@PathVariable Long id, @RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "expense.create")) {
            throw new ForbiddenException("No tiene permiso para registrar gastos");
        }
        return expenseService.uploadReceipt(id, file);
    }

    @DeleteMapping("/{id}")
    public void deleteExpense(@PathVariable Long id, @RequestParam(required = false) String reason, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede eliminar gastos");
        }
        expenseService.deleteExpense(id, reason);
    }

}