package com.omnigestion.backend.product;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private UserService userService;

    @GetMapping
    public List<ProductDTO> getAllProducts(@RequestParam(required = false) String search, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.view")) {
            throw new ForbiddenException("No tiene permiso para ver productos");
        }
        return productService.listActiveProducts(search, userService.hasPermission(userId, "product.edit"));
    }

    @GetMapping("/{id}/price-history")
    public List<PriceHistoryDTO> getPriceHistory(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.view")) {
            throw new ForbiddenException("No tiene permiso para ver productos");
        }
        return productService.getPriceHistory(id, userService.hasPermission(userId, "product.edit"));
    }

    @PostMapping
    public ProductDTO createProduct(@RequestBody ProductDTO dto, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.edit")) {
            throw new ForbiddenException("No tiene permiso para crear productos");
        }
        return productService.createProduct(dto);
    }

    @PostMapping("/{id}/image")
    public ProductDTO uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.edit")) {
            throw new ForbiddenException("No tiene permiso para editar productos");
        }
        return productService.uploadImage(id, file);
    }

    @PutMapping("/{id}")
    public ProductDTO updateProduct(@PathVariable Long id, @RequestBody ProductDTO dto, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.edit")) {
            throw new ForbiddenException("No tiene permiso para editar productos");
        }
        return productService.updateProduct(id, dto);
    }

    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable Long id, @RequestParam(required = false) String reason, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!userService.hasPermission(userId, "product.edit")) {
            throw new ForbiddenException("No tiene permiso para eliminar productos");
        }
        productService.deleteProduct(id, reason);
    }
}