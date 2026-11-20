package com.omnigestion.backend.pos;

import com.omnigestion.backend.cash.CashSession;
import com.omnigestion.backend.cash.CashSessionService;
import com.omnigestion.backend.product.Product;
import com.omnigestion.backend.product.ProductRepository;
import com.omnigestion.backend.stock.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Set;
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

    @Autowired
    private CashSessionService cashSessionService;

    static final Set<String> VALID_PAYMENT_METHODS = Set.of("cash", "debit", "credit", "transfer", "mercadopago");

    @Transactional
    public SaleDTO createSale(SaleDTO dto, Long userId) {
        Sale sale = new Sale();
        sale.setPaymentMethod(resolvePaymentMethod(dto.getPaymentMethod()));

        // Validate every item before touching stock, so an invalid cart changes nothing.
        if (dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new IllegalArgumentException("La venta debe tener al menos un producto");
        }
        for (SaleItemDTO itemDto : dto.getItems()) {
            if (itemDto == null || itemDto.getProductId() == null) {
                throw new IllegalArgumentException("Falta el producto en un ítem de la venta");
            }
            if (itemDto.getQuantity() == null || itemDto.getQuantity() <= 0) {
                throw new IllegalArgumentException("La cantidad de cada producto debe ser mayor a cero");
            }
        }

        // Selling requires the seller's register to be open; checked before any stock is locked.
        CashSession cashSession = cashSessionService.requireOpenSession(userId);
        sale.setCashSession(cashSession);

        List<SaleItem> confirmedItems = new ArrayList<>();
        double total = 0;

        // Lock stock rows in ascending product id order so concurrent sales cannot deadlock;
        // items are then processed in cart order.
        stockService.lockStock(dto.getItems().stream()
                .map(SaleItemDTO::getProductId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList()));

        for (SaleItemDTO itemDto : dto.getItems()) {
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));

            int availableStock = stockService.getAvailableQuantity(product.getId());
            int requestedQuantity = itemDto.getQuantity();

            boolean split = itemDto.getSplitSale() != null && itemDto.getSplitSale();

            int quantityToSell;
            int quantityPending;

            if (availableStock >= requestedQuantity) {
                quantityToSell = requestedQuantity;
                quantityPending = 0;
            } else if (split) {
                quantityToSell = availableStock;
                quantityPending = requestedQuantity - availableStock;
            } else {
                quantityToSell = 0;
                quantityPending = requestedQuantity;
            }

            LocalDate estimatedArrivalDate = quantityPending > 0
                    ? parseEstimatedArrivalDate(itemDto.getEstimatedArrivalDate())
                    : null;

            if (quantityToSell > 0) {
                SaleItem item = new SaleItem();
                item.setSale(sale);
                item.setProduct(product);
                item.setQuantity(quantityToSell);
                item.setUnitPrice(product.getSalePrice());
                confirmedItems.add(item);
                total += product.getSalePrice() * quantityToSell;
                stockService.adjustStock(product.getId(), "out", quantityToSell, "venta");
            }

            if (quantityPending > 0) {
                SaleItem pendingItem = new SaleItem();
                pendingItem.setProduct(product);
                pendingItem.setQuantity(quantityPending);
                pendingItem.setUnitPrice(product.getSalePrice());
                SaleItem savedPendingItem = saleItemRepository.save(pendingItem);

                PendingOrder pendingOrder = new PendingOrder();
                pendingOrder.setSaleItem(savedPendingItem);
                pendingOrder.setCustomerName(itemDto.getCustomerName());
                pendingOrder.setCustomerPhone(itemDto.getCustomerPhone());
                pendingOrder.setEstimatedArrivalDate(estimatedArrivalDate);
                pendingOrderRepository.save(pendingOrder);
            }
        }

        if (confirmedItems.isEmpty()) {
            return null;
        }

        sale.setItems(confirmedItems);
        sale.setTotal(total);

        Sale saved = saleRepository.save(sale);
        return toDTO(saved);
    }

    public List<SaleDTO> listSales() {
        return saleRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public SaleDTO getSaleById(Long id) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada"));
        return toDTO(sale);
    }

    public List<PendingOrderDTO> listPendingOrders() {
        return pendingOrderRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public SaleDTO markAsDelivered(Long pendingOrderId, String paymentMethod, Long userId) {
        String resolvedPaymentMethod = resolvePaymentMethod(paymentMethod);

        // Delivering charges the customer, so it also requires an open register.
        CashSession cashSession = cashSessionService.requireOpenSession(userId);

        PendingOrder pendingOrder = pendingOrderRepository.findById(pendingOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Orden pendiente no encontrada"));

        if (!"pending".equals(pendingOrder.getStatus())) {
            throw new IllegalArgumentException("El pedido no está pendiente");
        }

        SaleItem saleItem = pendingOrder.getSaleItem();

        if (stockService.getAvailableQuantity(saleItem.getProduct().getId()) < saleItem.getQuantity()) {
            throw new IllegalArgumentException("Stock insuficiente: registre el ingreso de la mercadería antes de entregar el pedido");
        }
        stockService.adjustStock(saleItem.getProduct().getId(), "out", saleItem.getQuantity(), "entrega pedido");

        pendingOrder.setStatus("delivered");
        pendingOrderRepository.save(pendingOrder);

        Sale sale = new Sale();
        sale.setPaymentMethod(resolvedPaymentMethod);
        sale.setCashSession(cashSession);
        saleItem.setSale(sale);
        sale.setItems(List.of(saleItem));
        sale.setTotal(saleItem.getUnitPrice() * saleItem.getQuantity());

        Sale saved = saleRepository.save(sale);
        return toDTO(saved);
    }

    @Transactional
    public void cancelPendingOrder(Long pendingOrderId) {
        PendingOrder pendingOrder = pendingOrderRepository.findById(pendingOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Pedido pendiente no encontrado"));

        if (!"pending".equals(pendingOrder.getStatus())) {
            throw new IllegalArgumentException("El pedido no está pendiente");
        }

        pendingOrder.setStatus("cancelled");
        pendingOrderRepository.save(pendingOrder);
    }

    // Null keeps the historical default; anything outside the supported set is rejected.
    private String resolvePaymentMethod(String paymentMethod) {
        if (paymentMethod == null) {
            return "cash";
        }
        if (!VALID_PAYMENT_METHODS.contains(paymentMethod)) {
            throw new IllegalArgumentException("Medio de pago no válido");
        }
        return paymentMethod;
    }

    private LocalDate parseEstimatedArrivalDate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Debe indicar la fecha estimada de llegada");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha estimada de llegada no es válida", e);
        }
    }

    private SaleDTO toDTO(Sale sale) {
        SaleDTO dto = new SaleDTO();
        dto.setId(sale.getId());
        dto.setTotal(sale.getTotal());
        dto.setStatus(sale.getStatus());
        dto.setPaymentMethod(sale.getPaymentMethod());
        dto.setDate(sale.getDate().toString());
        dto.setItems(sale.getItems().stream().map(item -> {
            SaleItemDTO itemDto = new SaleItemDTO();
            itemDto.setProductId(item.getProduct().getId());
            itemDto.setProductName(item.getProduct().getName());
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
        dto.setUnitPrice(pendingOrder.getSaleItem().getUnitPrice());
        dto.setCustomerName(pendingOrder.getCustomerName());
        dto.setCustomerPhone(pendingOrder.getCustomerPhone());
        dto.setEstimatedArrivalDate(pendingOrder.getEstimatedArrivalDate().toString());
        dto.setStatus(pendingOrder.getStatus());
        return dto;
    }
}