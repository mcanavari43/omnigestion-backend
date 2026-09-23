package com.omnigestion.backend.pos;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sales")
public class SaleController {

    @Autowired
    private SaleService saleService;

    @PostMapping
    public SaleDTO createSale(@RequestBody SaleDTO dto) {
        return saleService.createSale(dto);
    }

    @GetMapping
    public List<SaleDTO> getAllSales() {
        return saleService.listSales();
    }

    @GetMapping("/{id}")
    public SaleDTO getSaleById(@PathVariable Long id) {
        return saleService.getSaleById(id);
    }

    @GetMapping("/pending-orders")
    public List<PendingOrderDTO> getPendingOrders() {
        return saleService.listPendingOrders();
    }

    @PostMapping("/pending-orders/{id}/deliver")
    public void markAsDelivered(@PathVariable Long id) {
        saleService.markAsDelivered(id);
    }

    @PostMapping("/pending-orders/{id}/cancel")
    public void cancelPendingOrder(@PathVariable Long id) {
        saleService.cancelPendingOrder(id);
    }

}