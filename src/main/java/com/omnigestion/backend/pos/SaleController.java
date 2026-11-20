package com.omnigestion.backend.pos;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sales")
public class SaleController {

    @Autowired
    private SaleService saleService;

    @Autowired
    private UserService userService;

    @PostMapping
    public SaleDTO createSale(@Valid @RequestBody SaleDTO dto, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "sale.create")) {
            throw new ForbiddenException("No tiene permiso para registrar ventas");
        }
        return saleService.createSale(dto, userId);
    }

    @GetMapping
    public List<SaleDTO> getAllSales(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "sale.view")) {
            throw new ForbiddenException("No tiene permiso para ver ventas");
        }
        return saleService.listSales();
    }

    @GetMapping("/{id}")
    public SaleDTO getSaleById(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "sale.view")) {
            throw new ForbiddenException("No tiene permiso para ver ventas");
        }
        return saleService.getSaleById(id);
    }

    @GetMapping("/pending-orders")
    public List<PendingOrderDTO> getPendingOrders(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "pending_order.manage")) {
            throw new ForbiddenException("No tiene permiso para ver pedidos pendientes");
        }
        return saleService.listPendingOrders();
    }

    @PostMapping("/pending-orders/{id}/deliver")
    public SaleDTO markAsDelivered(@PathVariable Long id, @RequestParam(defaultValue = "cash") String paymentMethod, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "pending_order.manage")) {
            throw new ForbiddenException("No tiene permiso para gestionar pedidos pendientes");
        }
        return saleService.markAsDelivered(id, paymentMethod, userId);
    }

    @PostMapping("/pending-orders/{id}/cancel")
    public void cancelPendingOrder(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "sale.cancel")) {
            throw new ForbiddenException("No tiene permiso para cancelar pedidos");
        }
        saleService.cancelPendingOrder(id);
    }

}