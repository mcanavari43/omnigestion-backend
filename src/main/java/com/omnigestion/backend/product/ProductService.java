package com.omnigestion.backend.product;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;


@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    public List<ProductDTO> listActiveProducts() {
        return productRepository.findAll()
                .stream()
                .filter(Product::getActive)
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    private ProductDTO toDTO(Product product){
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setExternalCode(product.getExternalCode());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setSalePrice(product.getSalePrice());
        dto.setCostPrice(product.getCostPrice());
        dto.setImage(product.getImage());
        dto.setActive(product.getActive());
        return dto;
    }
}