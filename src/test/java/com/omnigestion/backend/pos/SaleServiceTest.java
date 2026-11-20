package com.omnigestion.backend.pos;

import com.omnigestion.backend.cash.CashSession;
import com.omnigestion.backend.cash.CashSessionService;
import com.omnigestion.backend.product.Product;
import com.omnigestion.backend.product.ProductRepository;
import com.omnigestion.backend.stock.StockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {

    @Mock
    private SaleRepository saleRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private StockService stockService;
    @Mock
    private SaleItemRepository saleItemRepository;
    @Mock
    private PendingOrderRepository pendingOrderRepository;
    @Mock
    private CashSessionService cashSessionService;

    @InjectMocks
    private SaleService saleService;

    private static final Long USER_ID = 7L;

    private CashSession openRegister() {
        CashSession session = new CashSession();
        session.setId(42L);
        when(cashSessionService.requireOpenSession(USER_ID)).thenReturn(session);
        return session;
    }

    private SaleItemDTO pendingCartItem(int requestedQuantity, int availableStock) {
        Product product = new Product();
        product.setId(1L);
        product.setSalePrice(800.0);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockService.getAvailableQuantity(1L)).thenReturn(availableStock);
        when(saleItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SaleItemDTO itemDto = new SaleItemDTO();
        itemDto.setProductId(1L);
        itemDto.setQuantity(requestedQuantity);
        itemDto.setCustomerName("Juan Perez");
        itemDto.setCustomerPhone("11-5555-4444");
        itemDto.setEstimatedArrivalDate("2026-09-20");
        return itemDto;
    }

    private void assertPendingOrderSaved(int expectedQuantity) {
        ArgumentCaptor<PendingOrder> captor = ArgumentCaptor.forClass(PendingOrder.class);
        verify(pendingOrderRepository).save(captor.capture());
        PendingOrder saved = captor.getValue();
        assertEquals(expectedQuantity, saved.getSaleItem().getQuantity());
        assertEquals(1L, saved.getSaleItem().getProduct().getId());
        assertEquals("Juan Perez", saved.getCustomerName());
        assertEquals("11-5555-4444", saved.getCustomerPhone());
        assertEquals(LocalDate.of(2026, 9, 20), saved.getEstimatedArrivalDate());
        assertEquals("pending", saved.getStatus());
    }

    @Test
    void shouldCreatePendingOrderWhenStockIsInsufficient() {
        // Arrange
        openRegister();
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(pendingCartItem(100, 0)));

        // Act
        SaleDTO result = saleService.createSale(saleDto, USER_ID);

        // Assert
        // No item was confirmed, so no Sale exists and createSale returns null by contract.
        assertNull(result);
        assertPendingOrderSaved(100);
        verify(stockService, never()).adjustStock(eq(1L), eq("out"), anyInt(), anyString());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldSplitSaleWhenStockIsPartial() {
        // Arrange
        openRegister();
        SaleItemDTO itemDto = pendingCartItem(3, 2);
        itemDto.setSplitSale(true);
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(itemDto));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.createSale(saleDto, USER_ID);

        // Assert
        verify(stockService).adjustStock(1L, "out", 2, "venta");
        assertPendingOrderSaved(1);
        ArgumentCaptor<Sale> captor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(captor.capture());
        assertEquals(1, captor.getValue().getItems().size());
        assertEquals(2, captor.getValue().getItems().get(0).getQuantity());
        assertEquals(1600.0, result.getTotal());
    }

    private PendingOrder pendingOrder(String status, int quantity) {
        Product product = new Product();
        product.setId(1L);
        product.setName("producto");

        SaleItem saleItem = new SaleItem();
        saleItem.setProduct(product);
        saleItem.setQuantity(quantity);
        saleItem.setUnitPrice(100.0);

        PendingOrder pendingOrder = new PendingOrder();
        pendingOrder.setSaleItem(saleItem);
        pendingOrder.setStatus(status);
        return pendingOrder;
    }

    @Test
    void shouldRejectDeliveryIfNotPending() {
        // Arrange
        openRegister();
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder("delivered", 2)));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.markAsDelivered(1L, "cash", USER_ID));

        // Assert
        assertEquals("El pedido no está pendiente", ex.getMessage());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldRejectDeliveryWithoutStock() {
        // Arrange
        openRegister();
        PendingOrder order = pendingOrder("pending", 5);
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(stockService.getAvailableQuantity(1L)).thenReturn(2);

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.markAsDelivered(1L, "cash", USER_ID));

        // Assert
        assertEquals("Stock insuficiente: registre el ingreso de la mercadería antes de entregar el pedido", ex.getMessage());
        assertEquals("pending", order.getStatus());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(pendingOrderRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldDecrementStockOnDelivery() {
        // Arrange
        openRegister();
        PendingOrder order = pendingOrder("pending", 5);
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(stockService.getAvailableQuantity(1L)).thenReturn(5);
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.markAsDelivered(1L, "credit", USER_ID);

        // Assert
        verify(stockService).adjustStock(1L, "out", 5, "entrega pedido");
        assertEquals("delivered", order.getStatus());
        assertEquals("credit", result.getPaymentMethod());
        assertEquals(500.0, result.getTotal());
    }

    @Test
    void shouldRejectCancelIfNotPending() {
        // Arrange
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder("cancelled", 2)));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.cancelPendingOrder(1L));

        // Assert
        assertEquals("El pedido no está pendiente", ex.getMessage());
        verify(pendingOrderRepository, never()).save(any());
    }

    private SaleDTO pendingSale(String estimatedArrivalDate) {
        SaleItemDTO itemDto = new SaleItemDTO();
        itemDto.setProductId(1L);
        itemDto.setQuantity(2);
        itemDto.setEstimatedArrivalDate(estimatedArrivalDate);

        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(itemDto));

        Product product = new Product();
        product.setId(1L);
        product.setSalePrice(100.0);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockService.getAvailableQuantity(1L)).thenReturn(0);
        return saleDto;
    }

    @Test
    void shouldRejectMissingArrivalDate() {
        // Arrange
        openRegister();
        SaleDTO saleDto = pendingSale(" ");

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.createSale(saleDto, USER_ID));

        // Assert
        assertEquals("Debe indicar la fecha estimada de llegada", ex.getMessage());
        verify(saleItemRepository, never()).save(any());
        verify(pendingOrderRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidArrivalDate() {
        // Arrange
        openRegister();
        SaleDTO saleDto = pendingSale("not-a-date");

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.createSale(saleDto, USER_ID));

        // Assert
        assertEquals("La fecha estimada de llegada no es válida", ex.getMessage());
        verify(saleItemRepository, never()).save(any());
        verify(pendingOrderRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    private SaleItemDTO cartItem(Long productId, int quantity) {
        Product product = new Product();
        product.setId(productId);
        product.setName("producto " + productId);
        product.setSalePrice(100.0);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(stockService.getAvailableQuantity(productId)).thenReturn(10);

        SaleItemDTO itemDto = new SaleItemDTO();
        itemDto.setProductId(productId);
        itemDto.setQuantity(quantity);
        return itemDto;
    }

    @Test
    void shouldDecrementStockOnSale() {
        // Arrange
        openRegister();
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(cartItem(1L, 3)));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.createSale(saleDto, USER_ID);

        // Assert
        verify(stockService).adjustStock(1L, "out", 3, "venta");
        ArgumentCaptor<Sale> captor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(captor.capture());
        assertEquals(1, captor.getValue().getItems().size());
        assertEquals(3, captor.getValue().getItems().get(0).getQuantity());
        assertEquals(300.0, result.getTotal());
    }

    @Test
    void shouldLockInIdOrderAndKeepCartOrder() {
        // Arrange
        openRegister();
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(cartItem(5L, 1), cartItem(2L, 1)));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.createSale(saleDto, USER_ID);

        // Assert
        verify(stockService).lockStock(List.of(2L, 5L));
        ArgumentCaptor<Sale> captor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(captor.capture());
        assertEquals(5L, captor.getValue().getItems().get(0).getProduct().getId());
        assertEquals(2L, captor.getValue().getItems().get(1).getProduct().getId());
        assertEquals(5L, result.getItems().get(0).getProductId());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void shouldRejectSaleWithNullOrNonPositiveQuantity(Integer quantity) {
        // Arrange
        SaleItemDTO itemDto = new SaleItemDTO();
        itemDto.setProductId(1L);
        itemDto.setQuantity(quantity);
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(itemDto));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.createSale(saleDto, USER_ID));

        // Assert
        assertEquals("La cantidad de cada producto debe ser mayor a cero", ex.getMessage());
        verify(stockService, never()).lockStock(any());
        verify(saleRepository, never()).save(any());
        verify(saleItemRepository, never()).save(any());
        verify(pendingOrderRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"cash", "debit", "credit", "transfer", "mercadopago"})
    void shouldAcceptValidPaymentMethodOnSale(String paymentMethod) {
        // Arrange
        openRegister();
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(cartItem(1L, 1)));
        saleDto.setPaymentMethod(paymentMethod);
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.createSale(saleDto, USER_ID);

        // Assert
        assertEquals(paymentMethod, result.getPaymentMethod());
    }

    @Test
    void shouldDefaultNullPaymentMethodToCashOnSale() {
        // Arrange
        openRegister();
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(cartItem(1L, 1)));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.createSale(saleDto, USER_ID);

        // Assert
        assertEquals("cash", result.getPaymentMethod());
    }

    @ParameterizedTest
    @ValueSource(strings = {"card", "bitcoin", "", "CASH"})
    void shouldRejectInvalidPaymentMethodOnSale(String paymentMethod) {
        // Arrange
        SaleItemDTO itemDto = new SaleItemDTO();
        itemDto.setProductId(1L);
        itemDto.setQuantity(1);
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(itemDto));
        saleDto.setPaymentMethod(paymentMethod);

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.createSale(saleDto, USER_ID));

        // Assert
        assertEquals("Medio de pago no válido", ex.getMessage());
        verify(stockService, never()).lockStock(any());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(saleRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"cash", "debit", "credit", "transfer", "mercadopago"})
    void shouldAcceptValidPaymentMethodOnDelivery(String paymentMethod) {
        // Arrange
        openRegister();
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder("pending", 1)));
        when(stockService.getAvailableQuantity(1L)).thenReturn(1);
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.markAsDelivered(1L, paymentMethod, USER_ID);

        // Assert
        assertEquals(paymentMethod, result.getPaymentMethod());
    }

    @Test
    void shouldDefaultNullPaymentMethodToCashOnDelivery() {
        // Arrange
        openRegister();
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder("pending", 1)));
        when(stockService.getAvailableQuantity(1L)).thenReturn(1);
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        SaleDTO result = saleService.markAsDelivered(1L, null, USER_ID);

        // Assert
        assertEquals("cash", result.getPaymentMethod());
    }

    @Test
    void shouldRejectInvalidPaymentMethodOnDelivery() {
        // Arrange
        // No stubbing: validation must fail before the pending order is even loaded.

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.markAsDelivered(1L, "card", USER_ID));

        // Assert
        assertEquals("Medio de pago no válido", ex.getMessage());
        verify(pendingOrderRepository, never()).findById(anyLong());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldRejectSaleWithoutOpenRegister() {
        // Arrange
        SaleItemDTO itemDto = new SaleItemDTO();
        itemDto.setProductId(1L);
        itemDto.setQuantity(1);
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(itemDto));
        when(cashSessionService.requireOpenSession(USER_ID))
                .thenThrow(new IllegalArgumentException("Abrí la caja antes de vender"));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.createSale(saleDto, USER_ID));

        // Assert
        assertEquals("Abrí la caja antes de vender", ex.getMessage());
        verify(stockService, never()).lockStock(any());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(saleRepository, never()).save(any());
        verify(saleItemRepository, never()).save(any());
        verify(pendingOrderRepository, never()).save(any());
    }

    @Test
    void shouldLinkSaleToOpenRegister() {
        // Arrange
        CashSession session = openRegister();
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(cartItem(1L, 2)));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        saleService.createSale(saleDto, USER_ID);

        // Assert
        ArgumentCaptor<Sale> captor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(captor.capture());
        assertSame(session, captor.getValue().getCashSession());
    }

    @Test
    void shouldRejectDeliveryWithoutOpenRegister() {
        // Arrange
        when(cashSessionService.requireOpenSession(USER_ID))
                .thenThrow(new IllegalArgumentException("Abrí la caja antes de vender"));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.markAsDelivered(1L, "cash", USER_ID));

        // Assert
        assertEquals("Abrí la caja antes de vender", ex.getMessage());
        verify(pendingOrderRepository, never()).findById(anyLong());
        verify(pendingOrderRepository, never()).save(any());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldLinkDeliveryToOpenRegister() {
        // Arrange
        CashSession session = openRegister();
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder("pending", 1)));
        when(stockService.getAvailableQuantity(1L)).thenReturn(1);
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        saleService.markAsDelivered(1L, "debit", USER_ID);

        // Assert
        ArgumentCaptor<Sale> captor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(captor.capture());
        assertSame(session, captor.getValue().getCashSession());
    }
}
