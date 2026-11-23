package com.omnigestion.backend.expense;

import com.omnigestion.backend.ImageStorage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service

public class ExpenseService {
    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ImageStorage imageStorage;

    public List<ExpenseDTO> listExpenses() {
        return expenseRepository.findAll().stream()
                .filter(Expense::getActive)
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public ExpenseDTO createExpense(ExpenseDTO dto) {
        Expense expense = new Expense();
        expense.setReceiptImage(dto.getReceiptImage());
        expense.setAmount(dto.getAmount());
        expense.setDate(LocalDate.parse(dto.getDate()));
        expense.setCategory(dto.getCategory().toLowerCase().trim());
        expense.setActive(true);

        Expense saved = expenseRepository.save(expense);
        return toDTO(saved);
    }

    public ExpenseDTO updateExpense(Long id, ExpenseDTO dto) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gasto no encontrado"));

        expense.setReceiptImage(dto.getReceiptImage());
        expense.setAmount(dto.getAmount());
        expense.setDate(LocalDate.parse(dto.getDate()));
        expense.setCategory(dto.getCategory().toLowerCase().trim());

        Expense saved = expenseRepository.save(expense);
        return toDTO(saved);
    }

    public void deleteExpense(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el motivo de la eliminación");
        }
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gasto no encontrado"));
        if (!Boolean.TRUE.equals(expense.getActive())) {
            throw new IllegalArgumentException("El gasto ya fue eliminado");
        }

        expense.setActive(false);
        expense.setDeleteReason(reason.trim());
        expenseRepository.save(expense);
    }

    public List<String> suggestSimilarCategories(String input) {
        String normalized = input == null ? "" : input.toLowerCase().trim();
        if (normalized.isEmpty()) {
            return List.of();
        }

        List<String> existingCategories = expenseRepository.findDistinctCategories();

        // Prefix matches help while the user is still typing; edit distance <= 2 catches typos
        return existingCategories.stream()
                .filter(cat -> !cat.equals(normalized)
                        && (cat.startsWith(normalized) || levenshteinDistance(cat, normalized) <= 2))
                .sorted()
                .collect(Collectors.toList());
    }

    private int levenshteinDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            for (int j = 0; j <= b.length(); j++) {
                if (i == 0) {
                    dp[i][j] = j;
                } else if (j == 0) {
                    dp[i][j] = i;
                } else {
                    int cost = (a.charAt(i - 1) == b.charAt(j - 1)) ? 0 : 1;
                    dp[i][j] = Math.min(
                            Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                            dp[i - 1][j - 1] + cost
                    );
                }
            }
        }

        return dp[a.length()][b.length()];
    }

    public List<ExpenseDTO> filterExpenses(String category, String fromDate, String toDate) {
        // Parse up front so an invalid date is a 400 (IllegalArgumentException), not a 500
        LocalDate from = parseFilterDate(fromDate);
        LocalDate to = parseFilterDate(toDate);
        return expenseRepository.findAll().stream()
                .filter(Expense::getActive)
                .filter(e -> category == null || e.getCategory().equals(category.toLowerCase().trim()))
                .filter(e -> from == null || !e.getDate().isBefore(from))
                .filter(e -> to == null || !e.getDate().isAfter(to))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    private static LocalDate parseFilterDate(String date) {
        if (date == null || date.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(date.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Fecha inválida: " + date + " (formato AAAA-MM-DD)");
        }
    }

    public ExpenseDTO uploadReceipt(Long id, MultipartFile file) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gasto no encontrado"));

        try {
            String filename = imageStorage.store(file, "expenses");
            expense.setReceiptImage(filename);
            Expense saved = expenseRepository.save(expense);
            return toDTO(saved);

        } catch (IOException e) {
            throw new RuntimeException("Error al guardar el comprobante", e);
        }
    }

    // Totals of the active expenses per category within the optional date range (RF-27).
    public Map<String, Double> getTotalsByCategory(String fromDate, String toDate) {
        return filterExpenses(null, fromDate, toDate).stream()
                .collect(Collectors.groupingBy(ExpenseDTO::getCategory, TreeMap::new,
                        Collectors.summingDouble(ExpenseDTO::getAmount)));
    }

    private ExpenseDTO toDTO(Expense expense) {
        ExpenseDTO dto = new ExpenseDTO();
        dto.setId(expense.getId());
        dto.setReceiptImage(expense.getReceiptImage());
        dto.setAmount(expense.getAmount());
        dto.setDate(expense.getDate().toString());
        dto.setCategory(expense.getCategory());
        return dto;
    }

}
