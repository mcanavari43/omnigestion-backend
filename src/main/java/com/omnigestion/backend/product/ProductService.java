package com.omnigestion.backend.product;

import com.omnigestion.backend.stock.StockService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;


@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PriceHistoryRepository priceHistoryRepository;

    @Autowired
    private StockService stockService;

    public List<ProductDTO> listActiveProducts(String search) {
        List<Product> products;
        if (search == null || search.isBlank()){
            products = productRepository.findAll().stream()
                    .filter(Product::getActive)
                    .collect(Collectors.toList());
        } else {
            products = productRepository.searchActive(search);
        }
        return products.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public ProductDTO createProduct(ProductDTO dto) {
        if (dto.getExternalCode() != null && productRepository.existsByExternalCode(dto.getExternalCode())) {
            throw new IllegalArgumentException("Ya existe un producto con el mismo código externo");
        }

        Product product = new Product();
        product.setExternalCode(dto.getExternalCode());
        product.setName(dto.getName().toLowerCase().trim());
        product.setDescription(dto.getDescription());
        product.setSalePrice(dto.getSalePrice());
        product.setCostPrice(dto.getCostPrice());
        product.setImage(dto.getImage());
        product.setActive(true);

        Product saved = productRepository.save(product);

        stockService.createInitialStock(saved, null);
        return toDTO(saved);
    }

    public ProductDTO updateProduct(Long id,ProductDTO dto) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));

        if (dto.getExternalCode() != null && !dto.getExternalCode().equals(product.getExternalCode())
                && productRepository.existsByExternalCode(dto.getExternalCode())) {
            throw new IllegalArgumentException("Ya existe un producto con ese código externo");
        }

        if (!product.getSalePrice().equals(dto.getSalePrice())) {
            registerPriceChange(product, "sale_price",product.getSalePrice(),dto.getSalePrice());
        }
        if (!product.getCostPrice().equals(dto.getCostPrice())) {
            registerPriceChange(product, "sale_price",product.getCostPrice(),dto.getCostPrice());
        }

        product.setName(dto.getName().toLowerCase().trim());
        product.setExternalCode(dto.getExternalCode());
        product.setDescription(dto.getDescription());
        product.setSalePrice(dto.getSalePrice());
        product.setCostPrice(dto.getCostPrice());
        product.setImage(dto.getImage());

        Product saved = productRepository.save(product);
        return toDTO(saved);
    }

    public ProductDTO uploadImage(Long id, MultipartFile file) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));

        try {
            String uploadDir = "./uploads/products";
            Files.createDirectories(Paths.get(uploadDir));

            String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path filePath = Paths.get(uploadDir, filename);
            Files.copy(file.getInputStream(), filePath);

            product.setImage(filename);
            Product saved = productRepository.save(product);
            return toDTO(saved);

        } catch (IOException e) {
            throw new RuntimeException("Error al crear el directorio de carga", e);
        }
    }

    public void deleteProduct(Long id,String reason) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));

        product.setActive(false);
        product.setDeletionReason(reason);

        productRepository.save(product);
    }

    private void registerPriceChange(Product product, String type, Double previousValue, Double newValue) {
        PriceHistory history = new PriceHistory();
        history.setProduct(product);
        history.setType(type);
        history.setPreviousValue(previousValue);
        history.setNewValue(newValue);
        priceHistoryRepository.save(history);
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