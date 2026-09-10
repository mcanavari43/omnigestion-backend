package com.omnigestion.backend.pos;

import com.omnigestion.backend.product.Product;
import com.omnigestion.backend.product.ProductRepository;
import com.omnigestion.backend.stock.StockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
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

}