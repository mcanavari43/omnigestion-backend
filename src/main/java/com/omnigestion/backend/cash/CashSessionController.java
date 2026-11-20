package com.omnigestion.backend.cash;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cash")
public class CashSessionController {

    @Autowired
    private CashSessionService cashSessionService;

    @Autowired
    private UserService userService;

    @PostMapping("/open")
    public CashSessionDTO open(@RequestBody CashOpenDTO dto, HttpServletRequest request) {
        Long userId = requireCashPermission(request);
        return cashSessionService.open(userId, dto.getOpeningAmount());
    }

    // 200 with the open session and its running totals, 204 when the user has no open register.
    @GetMapping("/current")
    public ResponseEntity<CashSessionDTO> getCurrent(HttpServletRequest request) {
        Long userId = requireCashPermission(request);
        return cashSessionService.getCurrent(userId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/close")
    public CashSessionDTO close(@RequestBody CashCloseDTO dto, HttpServletRequest request) {
        Long userId = requireCashPermission(request);
        return cashSessionService.close(userId, dto.getCountedCash(), dto.getNotes());
    }

    @GetMapping("/sessions")
    public List<CashSessionDTO> listSessions(
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede ver los cierres de caja");
        }
        return cashSessionService.listSessions(fromDate, toDate);
    }

    // Anyone who charges money needs a register: sellers (sale.create) and whoever delivers
    // pending orders (pending_order.manage), since every delivery charges the remaining units.
    private Long requireCashPermission(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !(userService.hasPermission(userId, "sale.create")
                || userService.hasPermission(userId, "pending_order.manage"))) {
            throw new ForbiddenException("No tiene permiso para operar la caja");
        }
        return userId;
    }
}
