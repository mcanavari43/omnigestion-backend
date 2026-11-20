package com.omnigestion.backend.cash;

public class CashCloseDTO {

    private Double countedCash;

    private String notes;

    public Double getCountedCash() {
        return countedCash;
    }

    public void setCountedCash(Double countedCash) {
        this.countedCash = countedCash;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
