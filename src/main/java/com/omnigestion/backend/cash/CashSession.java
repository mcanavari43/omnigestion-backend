package com.omnigestion.backend.cash;

import com.omnigestion.backend.user.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "cash_session", indexes = {
        @Index(name = "idx_cash_session_user_status", columnList = "user_id, status"),
        @Index(name = "idx_cash_session_opened_at", columnList = "openedAt")
})
public class CashSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // "open" or "closed"
    private String status = "open";

    private LocalDateTime openedAt = LocalDateTime.now();

    private LocalDateTime closedAt;

    private Double openingAmount;

    // Totals per payment method, frozen when the session is closed
    private Double cashTotal;
    private Double debitTotal;
    private Double creditTotal;
    private Double transferTotal;
    private Double mercadopagoTotal;

    private Integer salesCount;

    private Double expectedCash;

    private Double countedCash;

    private Double difference;

    @Column(length = 500)
    private String notes;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getOpenedAt() {
        return openedAt;
    }

    public void setOpenedAt(LocalDateTime openedAt) {
        this.openedAt = openedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public Double getOpeningAmount() {
        return openingAmount;
    }

    public void setOpeningAmount(Double openingAmount) {
        this.openingAmount = openingAmount;
    }

    public Double getCashTotal() {
        return cashTotal;
    }

    public void setCashTotal(Double cashTotal) {
        this.cashTotal = cashTotal;
    }

    public Double getDebitTotal() {
        return debitTotal;
    }

    public void setDebitTotal(Double debitTotal) {
        this.debitTotal = debitTotal;
    }

    public Double getCreditTotal() {
        return creditTotal;
    }

    public void setCreditTotal(Double creditTotal) {
        this.creditTotal = creditTotal;
    }

    public Double getTransferTotal() {
        return transferTotal;
    }

    public void setTransferTotal(Double transferTotal) {
        this.transferTotal = transferTotal;
    }

    public Double getMercadopagoTotal() {
        return mercadopagoTotal;
    }

    public void setMercadopagoTotal(Double mercadopagoTotal) {
        this.mercadopagoTotal = mercadopagoTotal;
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
