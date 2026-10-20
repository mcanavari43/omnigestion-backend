package com.omnigestion.backend.pos;

import com.omnigestion.backend.product.Product;
import com.omnigestion.backend.product.ProductRepository;
import com.omnigestion.backend.stock.StockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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

    @InjectMocks
    private SaleService saleService;

    @Test
    void shouldCreatePendingOrderWhenStockIsInsufficient() {
        Product product = new Product();
        product.setId(1L);
        product.setSalePrice(800.0);

        SaleItemDTO itemDto = new SaleItemDTO();
        itemDto.setProductId(1L);
        itemDto.setQuantity(100);
        itemDto.setCustomerName("Juan Perez");
        itemDto.setCustomerPhone("11-5555-4444");
        itemDto.setEstimatedArrivalDate("2026-09-20");

        SaleDTO saleDto = new SaleDTO();
        List<SaleItemDTO> items = new ArrayList<>();
        items.add(itemDto);
        saleDto.setItems(items);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockService.checkAvailability(1L, 100)).thenReturn(false);
        when(saleItemRepository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));
        when(saleRepository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));

        SaleDTO result = saleService.createSale(saleDto);

        assertTrue(result.getItems().isEmpty());
        assertTrue(result.getTotal() == 0);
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
    void shouldRejectDeliveryWhenOrderIsNotPending() {
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder("delivered", 2)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.markAsDelivered(1L, "cash"));

        assertEquals("El pedido no está pendiente", ex.getMessage());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldRejectDeliveryWhenStockIsInsufficientAndSaveNothing() {
        PendingOrder order = pendingOrder("pending", 5);
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(stockService.getAvailableQuantity(1L)).thenReturn(2);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.markAsDelivered(1L, "cash"));

        assertEquals("Stock insuficiente: registre el ingreso de la mercadería antes de entregar el pedido", ex.getMessage());
        assertEquals("pending", order.getStatus());
        verify(stockService, never()).adjustStock(anyLong(), anyString(), anyInt(), anyString());
        verify(pendingOrderRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldDecrementStockAndCreateSaleWhenDelivered() {
        PendingOrder order = pendingOrder("pending", 5);
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(stockService.getAvailableQuantity(1L)).thenReturn(5);
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SaleDTO result = saleService.markAsDelivered(1L, "card");

        verify(stockService).adjustStock(1L, "out", 5, "entrega pedido");
        assertEquals("delivered", order.getStatus());
        assertEquals("card", result.getPaymentMethod());
        assertEquals(500.0, result.getTotal());
    }

    @Test
    void shouldRejectCancelWhenOrderIsNotPending() {
        when(pendingOrderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder("cancelled", 2)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.cancelPendingOrder(1L));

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
    void shouldRejectPendingOrderWithoutEstimatedArrivalDate() {
        SaleDTO saleDto = pendingSale(" ");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.createSale(saleDto));

        assertEquals("Debe indicar la fecha estimada de llegada", ex.getMessage());
        verify(saleItemRepository, never()).save(any());
        verify(pendingOrderRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void shouldRejectPendingOrderWithInvalidEstimatedArrivalDate() {
        SaleDTO saleDto = pendingSale("not-a-date");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> saleService.createSale(saleDto));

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
    void shouldSellConfirmedItemDecrementingStock() {
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(cartItem(1L, 3)));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SaleDTO result = saleService.createSale(saleDto);

        verify(stockService).adjustStock(1L, "out", 3, "venta");
        ArgumentCaptor<Sale> captor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(captor.capture());
        assertEquals(1, captor.getValue().getItems().size());
        assertEquals(3, captor.getValue().getItems().get(0).getQuantity());
        assertEquals(300.0, result.getTotal());
    }

    @Test
    void shouldLockStockInAscendingOrderAndKeepCartOrder() {
        SaleDTO saleDto = new SaleDTO();
        saleDto.setItems(List.of(cartItem(5L, 1), cartItem(2L, 1)));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SaleDTO result = saleService.createSale(saleDto);

        verify(stockService).lockStock(List.of(2L, 5L));
        ArgumentCaptor<Sale> captor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(captor.capture());
        assertEquals(5L, captor.getValue().getItems().get(0).getProduct().getId());
        assertEquals(2L, captor.getValue().getItems().get(1).getProduct().getId());
        assertEquals(5L, result.getItems().get(0).getProductId());
    }

}
