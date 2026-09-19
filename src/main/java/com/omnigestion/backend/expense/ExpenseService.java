package com.omnigestion.backend.expense;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service

public class ExpenseService {
    @Autowired
    private ExpenseRepository expenseRepository;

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
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gasto no encontrado"));

        expense.setActive(false);
        expense.setDeleteReason(reason);
        expenseRepository.save(expense);
    }

    public List<String> suggestSimilarCategories(String input) {
        String normalized = input.toLowerCase().trim();

        List<String> existingCategories = expenseRepository.findDistinctCategories();

        return existingCategories.stream()
                .filter(cat -> levenshteinDistance(cat, normalized) <= 2 && !cat.equals(normalized))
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
        return expenseRepository.findAll().stream()
                .filter(Expense::getActive)
                .filter(e -> category == null || e.getCategory().equals(category.toLowerCase().trim()))
                .filter(e -> fromDate == null || !e.getDate().isBefore(LocalDate.parse(fromDate)))
                .filter(e -> toDate == null || !e.getDate().isAfter(LocalDate.parse(toDate)))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public ExpenseDTO uploadReceipt(Long id, MultipartFile file) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gasto no encontrado"));

        try {
            String uploadDir = "./uploads/expenses";
            Files.createDirectories(Paths.get(uploadDir));

            String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path filePath = Paths.get(uploadDir, filename);
            Files.copy(file.getInputStream(), filePath);

            expense.setReceiptImage(filename);
            Expense saved = expenseRepository.save(expense);
            return toDTO(saved);

        } catch (IOException e) {
            throw new RuntimeException("Error al guardar el comprobante", e);
        }
    }

    public Map<String, Double> getTotalsByCategory() {
        return expenseRepository.findAll().stream()
                .filter(Expense::getActive)
                .collect(Collectors.groupingBy(Expense::getCategory, Collectors.summingDouble(Expense::getAmount)));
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
