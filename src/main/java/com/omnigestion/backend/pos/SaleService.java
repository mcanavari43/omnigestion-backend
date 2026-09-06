package com.omnigestion.backend.pos;

import com.omnigestion.backend.product.Product;
import com.omnigestion.backend.product.ProductRepository;
import com.omnigestion.backend.stock.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;
@Service
public class SaleService
{
    @Autowired
    private SaleRepository SaleRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StockService stockService;

    public SaleDTO createSale(SaleDTO dto) {
        Sale sale = new Sale();
        List<SaleItem> items = new ArrayList<>();
        double total = 0;

        for (SaleItemDTO itemDto : dto.getItems()) {
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));

            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProduct(product);
            item.setQuantity(itemDto.getQuantity());
            item.setUnitPrice(product.getSalePrice());

            items.add(item);
            total += product.getSalePrice() * itemDto.getQuantity();

            stockService.adjustStock(product.getId(), "out", itemDto.getQuantity(), "venta");
        }

        sale.setItems(items);
        sale.setTotal(total);

        Sale saved = SaleRepository.save(sale);
        return toDTO(saved);
    }

    private SaleDTO toDTO(Sale sale) {
        SaleDTO dto = new SaleDTO();
        dto.setId(sale.getId());
        dto.setTotal(sale.getTotal());
        dto.setStatus(sale.getStatus());
        dto.setItems(sale.getItems().stream().map(item -> {
            SaleItemDTO itemDto = new SaleItemDTO();
            itemDto.setProductId(item.getProduct().getId());
            itemDto.setQuantity(item.getQuantity());
            itemDto.setUnitPrice(item.getUnitPrice());
            return itemDto;
        }).collect(Collectors.toList()));
        return dto;
    }
}