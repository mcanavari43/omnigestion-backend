package com.omnigestion.backend.stock;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    @Autowired
    private StockService stockService;

    @GetMapping
    public List<StockDTO> getAllStock() {
        return stockService.listStock();
    }

    @GetMapping("/low")
    public List<StockDTO> getLowStock() {
        return stockService.listLowStock();
    }

    @PostMapping("/{productId}/movements")
    public StockDTO adjustStock(
            @PathVariable Long productId,
            @RequestParam String type,
            @RequestParam Integer quantity,
            @RequestParam String reason) {
        return stockService.adjustStock(productId, type, quantity, reason);
    }

    @PutMapping("/{productId}/minimum")
    public StockDTO setMinimumQuantity(
            @PathVariable Long productId,
            @RequestParam Integer minimumQuantity) {
        return stockService.setMinimumQuantity(productId, minimumQuantity);
    }
}
