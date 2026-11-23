package com.omnigestion.backend.stock;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    @Autowired
    private StockService stockService;

    @Autowired
    private UserService userService;

    @GetMapping
    public List<StockDTO> getAllStock(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.view")) {
            throw new ForbiddenException("No tiene permiso para ver stock");
        }
        return stockService.listStock();
    }

    @GetMapping("/low")
    public List<StockDTO> getLowStock(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.view")) {
            throw new ForbiddenException("No tiene permiso para ver stock");
        }
        return stockService.listLowStock();
    }

    @GetMapping("/{productId}/movements")
    public List<StockMovementDTO> getMovements(@PathVariable Long productId, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.view")) {
            throw new ForbiddenException("No tiene permiso para ver stock");
        }
        return stockService.listMovements(productId);
    }

    @PostMapping("/{productId}/movements")
    public StockDTO adjustStock(
            @PathVariable Long productId,
            @RequestParam String type,
            @RequestParam Integer quantity,
            @RequestParam String reason,
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "stock.adjust")) {
            throw new ForbiddenException("No tiene permiso para ajustar stock");
        }
        // Employees may only receive goods; any decrease must go through a sale so it is charged
        // and recorded in the sales history.
        if (!"in".equals(type) && !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede registrar salidas de stock. Las ventas se registran en Facturación.");
        }
        return stockService.adjustStock(productId, type, quantity, reason);
    }

    @PutMapping("/{productId}/minimum")
    public StockDTO setMinimumQuantity(
            @PathVariable Long productId,
            @RequestParam Integer minimumQuantity,
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede cambiar el stock mínimo");
        }
        return stockService.setMinimumQuantity(productId, minimumQuantity);
    }
}
