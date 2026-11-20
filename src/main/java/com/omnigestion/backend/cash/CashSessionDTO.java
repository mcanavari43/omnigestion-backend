package com.omnigestion.backend.cash;

import java.util.Map;

public class CashSessionDTO {

    private Long id;
    private Long userId;
    private String userName;
    private String status;
    private String openedAt;
    private String closedAt;
    private Double openingAmount;
    // Keyed by payment method code: cash, debit, credit, transfer, mercadopago
    private Map<String, Double> totals;
    private Integer salesCount;
    private Double expectedCash;
    private Double countedCash;
    private Double difference;
    private String notes;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getOpenedAt() {
        return openedAt;
    }

    public void setOpenedAt(String openedAt) {
        this.openedAt = openedAt;
    }

    public String getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(String closedAt) {
        this.closedAt = closedAt;
    }

    public Double getOpeningAmount() {
        return openingAmount;
    }

    public void setOpeningAmount(Double openingAmount) {
        this.openingAmount = openingAmount;
    }

    public Map<String, Double> getTotals() {
        return totals;
    }

    public void setTotals(Map<String, Double> totals) {
        this.totals = totals;
    }

    public Integer getSalesCount() {
        return salesCount;
    }

    public void setSalesCount(Integer salesCount) {
        this.salesCount = salesCount;
    }

    public Double getExpectedCash() {
        return expectedCash;
    }

    public void setExpectedCash(Double expectedCash) {
        this.expectedCash = expectedCash;
    }

    public Double getCountedCash() {
        return countedCash;
    }

    public void setCountedCash(Double countedCash) {
        this.countedCash = countedCash;
    }

    public Double getDifference() {
        return difference;
    }

    public void setDifference(Double difference) {
        this.difference = difference;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
