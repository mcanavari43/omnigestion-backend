package com.omnigestion.backend.pos;

public class SaleItemDTO {

    private Long productId;
    private Integer quantity;
    private Double unitPrice;
    private String productName;
    private String customerName;
    private String customerPhone;
    private String estimatedArrivalDate;

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Boolean getSplitSale() {
        return splitSale;
    }

    public void setSplitSale(Boolean splitSale) {
        this.splitSale = splitSale;
    }

    private Boolean splitSale;


    private boolean pendingOrder;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(Double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getEstimatedArrivalDate() {
        return estimatedArrivalDate;
    }

    public void setEstimatedArrivalDate(String estimatedArrivalDate) {
        this.estimatedArrivalDate = estimatedArrivalDate;
    }

    public boolean isPendingOrder() {
        return pendingOrder;
    }

    public void setPendingOrder(boolean pendingOrder) {
        this.pendingOrder = pendingOrder;
    }
}
