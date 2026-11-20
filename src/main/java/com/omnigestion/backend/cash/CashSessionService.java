package com.omnigestion.backend.cash;

import com.omnigestion.backend.pos.Sale;
import com.omnigestion.backend.pos.SaleRepository;
import com.omnigestion.backend.user.User;
import com.omnigestion.backend.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CashSessionService {

    static final String STATUS_OPEN = "open";
    static final String STATUS_CLOSED = "closed";

    // Same codes accepted by SaleService, in display order.
    static final List<String> PAYMENT_METHODS = List.of("cash", "debit", "credit", "transfer", "mercadopago");

    @Autowired
    private CashSessionRepository cashSessionRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public CashSessionDTO open(Long userId, Double openingAmount) {
        validateAmount(openingAmount, "Ingresá el monto inicial de la caja", "El monto inicial no puede ser negativo");

        // Lock the user row first so two simultaneous opens (double click, two tabs) are serialized
        // and the second one sees the first session instead of creating a duplicate.
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (cashSessionRepository.findFirstByUserIdAndStatus(userId, STATUS_OPEN).isPresent()) {
            throw new IllegalArgumentException("Ya tenés una caja abierta");
        }

        CashSession session = new CashSession();
        session.setUser(user);
        session.setStatus(STATUS_OPEN);
        session.setOpenedAt(LocalDateTime.now());
        session.setOpeningAmount(openingAmount);

        CashSession saved = cashSessionRepository.save(session);
        return toDTO(saved, computeTotals(List.of(), saved.getOpeningAmount()));
    }

    public Optional<CashSessionDTO> getCurrent(Long userId) {
        return cashSessionRepository.findFirstByUserIdAndStatus(userId, STATUS_OPEN)
                .map(session -> toDTO(session, liveTotals(session)));
    }

    @Transactional
    public CashSessionDTO close(Long userId, Double countedCash, String notes) {
        validateAmount(countedCash, "Ingresá el efectivo contado", "El efectivo contado no puede ser negativo");

        CashSession session = cashSessionRepository.findOpenForUpdateByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("No tenés una caja abierta"));

        SessionTotals totals = liveTotals(session);
        session.setCashTotal(totals.byMethod().get("cash"));
        session.setDebitTotal(totals.byMethod().get("debit"));
        session.setCreditTotal(totals.byMethod().get("credit"));
        session.setTransferTotal(totals.byMethod().get("transfer"));
        session.setMercadopagoTotal(totals.byMethod().get("mercadopago"));
        session.setSalesCount(totals.salesCount());
        session.setExpectedCash(totals.expectedCash());
        session.setCountedCash(countedCash);
        session.setDifference(round(countedCash - totals.expectedCash()));
        session.setNotes(notes == null || notes.isBlank() ? null : notes.trim());
        session.setStatus(STATUS_CLOSED);
        session.setClosedAt(LocalDateTime.now());

        CashSession saved = cashSessionRepository.save(session);
        return toDTO(saved, totals);
    }

    // Returns the user's open session, locked for the rest of the transaction, or rejects the sale.
    public CashSession requireOpenSession(Long userId) {
        return cashSessionRepository.findOpenForUpdateByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Abrí la caja antes de vender"));
    }

    public List<CashSessionDTO> listSessions(String fromDate, String toDate) {
        LocalDate from = parseDate(fromDate);
        LocalDate to = parseDate(toDate);
        return cashSessionRepository.findAllByOrderByOpenedAtDesc().stream()
                .filter(s -> from == null || !s.getOpenedAt().toLocalDate().isBefore(from))
                .filter(s -> to == null || !s.getOpenedAt().toLocalDate().isAfter(to))
                .map(s -> toDTO(s, STATUS_OPEN.equals(s.getStatus()) ? liveTotals(s) : storedTotals(s)))
                .collect(Collectors.toList());
    }

    private SessionTotals liveTotals(CashSession session) {
        List<Sale> sales = saleRepository.findByCashSessionId(session.getId()).stream()
                .filter(sale -> !"cancelled".equals(sale.getStatus()))
                .collect(Collectors.toList());
        return computeTotals(sales, session.getOpeningAmount());
    }

    private SessionTotals computeTotals(List<Sale> sales, Double openingAmount) {
        Map<String, Double> byMethod = new LinkedHashMap<>();
        PAYMENT_METHODS.forEach(method -> byMethod.put(method, 0.0));
        for (Sale sale : sales) {
            // Null payment method keeps the historical default (cash).
            String method = sale.getPaymentMethod() == null ? "cash" : sale.getPaymentMethod();
            double amount = sale.getTotal() == null ? 0.0 : sale.getTotal();
            byMethod.merge(method, amount, Double::sum);
        }
        byMethod.replaceAll((method, total) -> round(total));
        double expectedCash = round(valueOrZero(openingAmount) + byMethod.get("cash"));
        return new SessionTotals(byMethod, sales.size(), expectedCash);
    }

    private SessionTotals storedTotals(CashSession session) {
        Map<String, Double> byMethod = new LinkedHashMap<>();
        byMethod.put("cash", valueOrZero(session.getCashTotal()));
        byMethod.put("debit", valueOrZero(session.getDebitTotal()));
        byMethod.put("credit", valueOrZero(session.getCreditTotal()));
        byMethod.put("transfer", valueOrZero(session.getTransferTotal()));
        byMethod.put("mercadopago", valueOrZero(session.getMercadopagoTotal()));
        int salesCount = session.getSalesCount() == null ? 0 : session.getSalesCount();
        return new SessionTotals(byMethod, salesCount, valueOrZero(session.getExpectedCash()));
    }

    private void validateAmount(Double amount, String missingMessage, String negativeMessage) {
        if (amount == null || amount.isNaN() || amount.isInfinite()) {
            throw new IllegalArgumentException(missingMessage);
        }
        if (amount < 0) {
            throw new IllegalArgumentException(negativeMessage);
        }
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha no es válida", e);
        }
    }

    private static double valueOrZero(Double value) {
        return value == null ? 0.0 : value;
    }

    // Money is stored as Double across the project; round to cents to avoid floating point noise.
    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private CashSessionDTO toDTO(CashSession session, SessionTotals totals) {
        CashSessionDTO dto = new CashSessionDTO();
        dto.setId(session.getId());
        dto.setUserId(session.getUser().getId());
        dto.setUserName(session.getUser().getName() != null ? session.getUser().getName() : session.getUser().getUsername());
        dto.setStatus(session.getStatus());
        dto.setOpenedAt(session.getOpenedAt().toString());
        dto.setClosedAt(session.getClosedAt() == null ? null : session.getClosedAt().toString());
        dto.setOpeningAmount(session.getOpeningAmount());
        dto.setTotals(totals.byMethod());
        dto.setSalesCount(totals.salesCount());
        dto.setExpectedCash(totals.expectedCash());
        dto.setCountedCash(session.getCountedCash());
        dto.setDifference(session.getDifference());
        dto.setNotes(session.getNotes());
        return dto;
    }

    private record SessionTotals(Map<String, Double> byMethod, int salesCount, double expectedCash) {
    }
}
