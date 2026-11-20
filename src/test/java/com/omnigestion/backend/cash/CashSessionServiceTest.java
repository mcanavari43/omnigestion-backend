package com.omnigestion.backend.cash;

import com.omnigestion.backend.pos.Sale;
import com.omnigestion.backend.pos.SaleRepository;
import com.omnigestion.backend.user.User;
import com.omnigestion.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CashSessionServiceTest {

    @Mock
    private CashSessionRepository cashSessionRepository;
    @Mock
    private SaleRepository saleRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CashSessionService cashSessionService;

    private static final Long USER_ID = 7L;

    private User user() {
        User user = new User();
        user.setId(USER_ID);
        user.setName("Ana");
        user.setUsername("ana");
        return user;
    }

    private CashSession openSession(double openingAmount) {
        CashSession session = new CashSession();
        session.setId(42L);
        session.setUser(user());
        session.setStatus("open");
        session.setOpenedAt(LocalDateTime.of(2026, 11, 20, 9, 0));
        session.setOpeningAmount(openingAmount);
        return session;
    }

    private Sale sale(String paymentMethod, double total) {
        Sale sale = new Sale();
        sale.setPaymentMethod(paymentMethod);
        sale.setTotal(total);
        return sale;
    }

    @Test
    void shouldOpenRegisterWithOpeningAmount() {
        // Arrange
        when(cashSessionRepository.findFirstByUserIdAndStatus(USER_ID, "open")).thenReturn(Optional.empty());
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user()));
        when(cashSessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CashSessionDTO result = cashSessionService.open(USER_ID, 5000.0);

        // Assert
        ArgumentCaptor<CashSession> captor = ArgumentCaptor.forClass(CashSession.class);
        verify(cashSessionRepository).save(captor.capture());
        CashSession saved = captor.getValue();
        assertEquals("open", saved.getStatus());
        assertEquals(5000.0, saved.getOpeningAmount());
        assertEquals(USER_ID, saved.getUser().getId());
        assertNotNull(saved.getOpenedAt());
        assertEquals("open", result.getStatus());
        assertEquals(5000.0, result.getExpectedCash());
        assertEquals(0, result.getSalesCount());
        assertEquals(0.0, result.getTotals().get("cash"));
    }

    @Test
    void shouldAllowOpeningWithZero() {
        // Arrange
        when(cashSessionRepository.findFirstByUserIdAndStatus(USER_ID, "open")).thenReturn(Optional.empty());
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user()));
        when(cashSessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CashSessionDTO result = cashSessionService.open(USER_ID, 0.0);

        // Assert
        assertEquals(0.0, result.getOpeningAmount());
    }

    @Test
    void shouldRejectNegativeOpeningAmount() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cashSessionService.open(USER_ID, -1.0));

        // Assert
        assertEquals("El monto inicial no puede ser negativo", ex.getMessage());
        verify(cashSessionRepository, never()).save(any());
    }

    @Test
    void shouldRejectMissingOpeningAmount() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cashSessionService.open(USER_ID, null));

        // Assert
        assertEquals("Ingresá el monto inicial de la caja", ex.getMessage());
        verify(cashSessionRepository, never()).save(any());
    }

    @Test
    void shouldRejectOpeningWhenAlreadyOpen() {
        // Arrange
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user()));
        when(cashSessionRepository.findFirstByUserIdAndStatus(USER_ID, "open"))
                .thenReturn(Optional.of(openSession(1000.0)));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cashSessionService.open(USER_ID, 500.0));

        // Assert
        assertEquals("Ya tenés una caja abierta", ex.getMessage());
        verify(cashSessionRepository, never()).save(any());
    }

    @Test
    void shouldCloseWithTotalsPerMethodAndSurplus() {
        // Arrange
        CashSession session = openSession(1000.0);
        when(cashSessionRepository.findOpenForUpdateByUserId(USER_ID)).thenReturn(Optional.of(session));
        when(saleRepository.findByCashSessionId(42L)).thenReturn(List.of(
                sale("cash", 300.0),
                sale("cash", 200.5),
                sale("debit", 150.0),
                sale("credit", 400.0),
                sale("transfer", 75.25),
                sale("mercadopago", 60.0)));
        when(cashSessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CashSessionDTO result = cashSessionService.close(USER_ID, 1510.5, "  sin novedades ");

        // Assert
        assertEquals(500.5, result.getTotals().get("cash"));
        assertEquals(150.0, result.getTotals().get("debit"));
        assertEquals(400.0, result.getTotals().get("credit"));
        assertEquals(75.25, result.getTotals().get("transfer"));
        assertEquals(60.0, result.getTotals().get("mercadopago"));
        assertEquals(6, result.getSalesCount());
        assertEquals(1500.5, result.getExpectedCash());
        assertEquals(1510.5, result.getCountedCash());
        assertEquals(10.0, result.getDifference());
        assertEquals("closed", result.getStatus());

        assertEquals("closed", session.getStatus());
        assertNotNull(session.getClosedAt());
        assertEquals(500.5, session.getCashTotal());
        assertEquals(150.0, session.getDebitTotal());
        assertEquals(400.0, session.getCreditTotal());
        assertEquals(75.25, session.getTransferTotal());
        assertEquals(60.0, session.getMercadopagoTotal());
        assertEquals(6, session.getSalesCount());
        assertEquals(1500.5, session.getExpectedCash());
        assertEquals(10.0, session.getDifference());
        assertEquals("sin novedades", session.getNotes());
        verify(cashSessionRepository).save(session);
    }

    @Test
    void shouldCloseWithShortage() {
        // Arrange
        CashSession session = openSession(500.0);
        when(cashSessionRepository.findOpenForUpdateByUserId(USER_ID)).thenReturn(Optional.of(session));
        when(saleRepository.findByCashSessionId(42L)).thenReturn(List.of(
                sale("cash", 0.1),
                sale("cash", 0.2),
                sale("debit", 1000.0)));
        when(cashSessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CashSessionDTO result = cashSessionService.close(USER_ID, 450.0, null);

        // Assert
        // Debit does not count towards the cash drawer; cents are rounded.
        assertEquals(500.3, result.getExpectedCash());
        assertEquals(-50.3, result.getDifference());
        assertEquals(-50.3, session.getDifference());
        assertEquals(null, session.getNotes());
    }

    @Test
    void shouldCloseBalancedWithNoSales() {
        // Arrange
        CashSession session = openSession(800.0);
        when(cashSessionRepository.findOpenForUpdateByUserId(USER_ID)).thenReturn(Optional.of(session));
        when(saleRepository.findByCashSessionId(42L)).thenReturn(List.of());
        when(cashSessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CashSessionDTO result = cashSessionService.close(USER_ID, 800.0, "");

        // Assert
        assertEquals(0, result.getSalesCount());
        assertEquals(800.0, result.getExpectedCash());
        assertEquals(0.0, result.getDifference());
    }

    @Test
    void shouldRejectCloseWhenNothingOpen() {
        // Arrange
        when(cashSessionRepository.findOpenForUpdateByUserId(USER_ID)).thenReturn(Optional.empty());

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cashSessionService.close(USER_ID, 100.0, null));

        // Assert
        assertEquals("No tenés una caja abierta", ex.getMessage());
        verify(cashSessionRepository, never()).save(any());
    }

    @Test
    void shouldRejectNegativeCountedCash() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cashSessionService.close(USER_ID, -5.0, null));

        // Assert
        assertEquals("El efectivo contado no puede ser negativo", ex.getMessage());
        verify(cashSessionRepository, never()).findOpenForUpdateByUserId(any());
        verify(cashSessionRepository, never()).save(any());
    }

    @Test
    void shouldReturnCurrentSessionWithRunningTotals() {
        // Arrange
        when(cashSessionRepository.findFirstByUserIdAndStatus(USER_ID, "open"))
                .thenReturn(Optional.of(openSession(1000.0)));
        when(saleRepository.findByCashSessionId(42L)).thenReturn(List.of(
                sale("cash", 250.0),
                sale("transfer", 100.0)));

        // Act
        Optional<CashSessionDTO> result = cashSessionService.getCurrent(USER_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(250.0, result.get().getTotals().get("cash"));
        assertEquals(100.0, result.get().getTotals().get("transfer"));
        assertEquals(2, result.get().getSalesCount());
        assertEquals(1250.0, result.get().getExpectedCash());
        assertEquals("Ana", result.get().getUserName());
    }

    @Test
    void shouldReturnEmptyWhenNoCurrentSession() {
        // Arrange
        when(cashSessionRepository.findFirstByUserIdAndStatus(USER_ID, "open")).thenReturn(Optional.empty());

        // Act
        Optional<CashSessionDTO> result = cashSessionService.getCurrent(USER_ID);

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldReturnOpenSessionWhenRequired() {
        // Arrange
        CashSession session = openSession(0.0);
        when(cashSessionRepository.findOpenForUpdateByUserId(USER_ID)).thenReturn(Optional.of(session));

        // Act
        CashSession result = cashSessionService.requireOpenSession(USER_ID);

        // Assert
        assertSame(session, result);
    }

    @Test
    void shouldRejectSellingWithoutOpenSession() {
        // Arrange
        when(cashSessionRepository.findOpenForUpdateByUserId(USER_ID)).thenReturn(Optional.empty());

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> cashSessionService.requireOpenSession(USER_ID));

        // Assert
        assertEquals("Abrí la caja antes de vender", ex.getMessage());
    }

    @Test
    void shouldListSessionsFilteredByOpeningDate() {
        // Arrange
        CashSession closed = openSession(100.0);
        closed.setId(1L);
        closed.setStatus("closed");
        closed.setOpenedAt(LocalDateTime.of(2026, 11, 18, 9, 0));
        closed.setClosedAt(LocalDateTime.of(2026, 11, 18, 18, 0));
        closed.setCashTotal(300.0);
        closed.setDebitTotal(50.0);
        closed.setSalesCount(3);
        closed.setExpectedCash(400.0);
        closed.setCountedCash(390.0);
        closed.setDifference(-10.0);

        CashSession older = openSession(100.0);
        older.setId(2L);
        older.setStatus("closed");
        older.setOpenedAt(LocalDateTime.of(2026, 11, 10, 9, 0));

        when(cashSessionRepository.findAllByOrderByOpenedAtDesc()).thenReturn(List.of(closed, older));

        // Act
        List<CashSessionDTO> result = cashSessionService.listSessions("2026-11-15", "2026-11-20");

        // Assert
        assertEquals(1, result.size());
        CashSessionDTO dto = result.get(0);
        assertEquals(300.0, dto.getTotals().get("cash"));
        assertEquals(50.0, dto.getTotals().get("debit"));
        assertEquals(0.0, dto.getTotals().get("credit"));
        assertEquals(400.0, dto.getExpectedCash());
        assertEquals(-10.0, dto.getDifference());
        verify(saleRepository, never()).findByCashSessionId(any());
    }
}
