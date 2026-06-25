package com.adtms.backend.service;

import com.adtms.backend.entity.Product;
import com.adtms.backend.entity.StockMovement;
import com.adtms.backend.exception.BadRequestException;
import com.adtms.backend.repository.ProductRepository;
import com.adtms.backend.repository.StockMovementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class StockService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private NotificationService notificationService;

    public List<StockMovement> getMovementsByProduct(Long productId) {
        return stockMovementRepository.findByProductId(productId);
    }

    public List<StockMovement> getAllMovements() {
        return stockMovementRepository.findAll();
    }

    @Transactional
    public Product adjustStock(Long productId, BigDecimal quantity, String notes) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

        BigDecimal newStock = product.getCurrentStock().add(quantity);
        if (newStock.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Adjustment would cause negative stock. Current: " + product.getCurrentStock());
        }

        product.setCurrentStock(newStock);
        Product savedProduct = productRepository.save(product);

        // Save movement log
        StockMovement movement = StockMovement.builder()
                .product(product)
                .type("ADJUSTMENT")
                .quantity(quantity)
                .notes(notes != null ? notes : "Manual adjustment")
                .build();
        stockMovementRepository.save(movement);

        // Low stock warning
        if (product.getCurrentStock().compareTo(product.getMinimumStockAlert()) <= 0 && product.getStatus().equals("ACTIVE")) {
            notificationService.createLowStockAlert(product);
        }

        return savedProduct;
    }
}
