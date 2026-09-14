package com.omnigestion.backend.pos;

import com.omnigestion.backend.product.Product;
import com.omnigestion.backend.product.ProductRepository;
import com.omnigestion.backend.stock.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;
@Service
public class SaleService
{
    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StockService stockService;

    @Autowired
    private SaleItemRepository saleItemRepository;

    @Autowired
    private PendingOrderRepository pendingOrderRepository;

    public SaleDTO createSale(SaleDTO dto) {
        Sale sale = new Sale();
        sale.setPaymentMethod(dto.getPaymentMethod() != null ? dto.getPaymentMethod() : "cash");

        List<SaleItem> confirmedItems = new ArrayList<>();
        double total = 0;

        for (SaleItemDTO itemDto : dto.getItems()) {
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));

            boolean hasStock = stockService.checkAvailability(product.getId(), itemDto.getQuantity());

            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProduct(product);
            item.setQuantity(itemDto.getQuantity());
            item.setUnitPrice(product.getSalePrice());

            if (hasStock) {
                confirmedItems.add(item);
                total += product.getSalePrice() * itemDto.getQuantity();
                stockService.adjustStock(product.getId(), "out", itemDto.getQuantity(), "venta");
            } else {
                item.setSale(null);
                SaleItem savedPendingItem = saleItemRepository.save(item);

                PendingOrder pendingOrder = new PendingOrder();
                pendingOrder.setSaleItem(savedPendingItem);
                pendingOrder.setCustomerName(itemDto.getCustomerName());
                pendingOrder.setCustomerPhone(itemDto.getCustomerPhone());
                pendingOrder.setEstimatedArrivalDate(LocalDate.parse(itemDto.getEstimatedArrivalDate()));
                pendingOrderRepository.save(pendingOrder);
            }
        }

        sale.setItems(confirmedItems);
        sale.setTotal(total);

        Sale saved = saleRepository.save(sale);
        return toDTO(saved);
    }

    public List<PendingOrderDTO> listPendingOrders() {
        return pendingOrderRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public void markAsDelivered(Long pendingOrderId) {
        PendingOrder pendingOrder = pendingOrderRepository.findById(pendingOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Orden pendiente no encontrada"));

        pendingOrder.setStatus("delivered");
        pendingOrderRepository.save(pendingOrder);
    }

    public void cancelPendingOrder(Long pendingOrderId) {
        PendingOrder pendingOrder = pendingOrderRepository.findById(pendingOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Pedido pendiente no encontrado"));

        pendingOrder.setStatus("cancelled");
        pendingOrderRepository.save(pendingOrder);
    }

    private SaleDTO toDTO(Sale sale) {
        SaleDTO dto = new SaleDTO();
        dto.setId(sale.getId());
        dto.setTotal(sale.getTotal());
        dto.setStatus(sale.getStatus());
        dto.setPaymentMethod(sale.getPaymentMethod());
        dto.setItems(sale.getItems().stream().map(item -> {
            SaleItemDTO itemDto = new SaleItemDTO();
            itemDto.setProductId(item.getProduct().getId());
            itemDto.setQuantity(item.getQuantity());
            itemDto.setUnitPrice(item.getUnitPrice());
            return itemDto;
        }).collect(Collectors.toList()));
        return dto;
    }

    private PendingOrderDTO toDTO(PendingOrder pendingOrder) {
        PendingOrderDTO dto = new PendingOrderDTO();
        dto.setId(pendingOrder.getId());
        dto.setProductId(pendingOrder.getSaleItem().getProduct().getId());
        dto.setProductName(pendingOrder.getSaleItem().getProduct().getName());
        dto.setQuantity(pendingOrder.getSaleItem().getQuantity());
        dto.setCustomerName(pendingOrder.getCustomerName());
        dto.setCustomerPhone(pendingOrder.getCustomerPhone());
        dto.setEstimatedArrivalDate(pendingOrder.getEstimatedArrivalDate().toString());
        dto.setStatus(pendingOrder.getStatus());
        return dto;
    }
}