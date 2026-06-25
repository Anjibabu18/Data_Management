package com.adtms.backend.service;

import com.adtms.backend.dto.ProductRequest;
import com.adtms.backend.entity.Category;
import com.adtms.backend.entity.Product;
import com.adtms.backend.exception.BadRequestException;
import com.adtms.backend.exception.ResourceNotFoundException;
import com.adtms.backend.repository.CategoryRepository;
import com.adtms.backend.repository.ProductRepository;
import com.adtms.backend.repository.PurchaseItemRepository;
import com.adtms.backend.repository.SaleItemRepository;
import com.adtms.backend.repository.StockMovementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PurchaseItemRepository purchaseItemRepository;

    @Autowired
    private SaleItemRepository saleItemRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    public Page<Product> getProducts(String search, Pageable pageable) {
        if (search != null && !search.isBlank()) {
            return productRepository.findByNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(search, search, pageable);
        }
        return productRepository.findAll(pageable);
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    public Product createProduct(ProductRequest request) {
        if (productRepository.existsByProductCode(request.getProductCode())) {
            throw new BadRequestException("Product code '" + request.getProductCode() + "' is already in use");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        Product product = Product.builder()
                .productCode(request.getProductCode())
                .name(request.getName())
                .category(category)
                .unit(request.getUnit())
                .looseUnit(request.getLooseUnit())
                .conversionFactor(request.getConversionFactor())
                .purchasePrice(request.getPurchasePrice())
                .sellingPrice(request.getSellingPrice())
                .minimumStockAlert(request.getMinimumStockAlert())
                .currentStock(java.math.BigDecimal.ZERO)
                .status(request.getStatus() != null ? request.getStatus().toUpperCase() : "ACTIVE")
                .build();

        return productRepository.save(product);
    }

    public Product updateProduct(Long id, ProductRequest request) {
        Product product = getProductById(id);

        if (!product.getProductCode().equals(request.getProductCode()) &&
            productRepository.existsByProductCode(request.getProductCode())) {
            throw new BadRequestException("Product code '" + request.getProductCode() + "' is already in use");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        product.setProductCode(request.getProductCode());
        product.setName(request.getName());
        product.setCategory(category);
        product.setUnit(request.getUnit());
        product.setLooseUnit(request.getLooseUnit());
        product.setConversionFactor(request.getConversionFactor());
        product.setPurchasePrice(request.getPurchasePrice());
        product.setSellingPrice(request.getSellingPrice());
        product.setMinimumStockAlert(request.getMinimumStockAlert());
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus().toUpperCase());
        }

        return productRepository.save(product);
    }

    /**
     * Deletes a product safely:
     *  1. Check if any purchase / sale / stock-movement rows reference this product.
     *  2. If yes  -> soft-delete (status = INACTIVE) to preserve history.
     *  3. If no   -> hard-delete, with a try-catch fallback to soft-delete.
     */
    @Transactional
    public Map<String, String> deleteProduct(Long id) {
        Product product = getProductById(id);

        boolean hasPurchases = purchaseItemRepository.existsByProductId(id);
        boolean hasSales     = saleItemRepository.existsByProductId(id);
        boolean hasMovements = stockMovementRepository.existsByProductId(id);

        Map<String, String> result = new HashMap<>();

        if (hasPurchases || hasSales || hasMovements) {
            // Soft-delete — preserve transaction history
            product.setStatus("INACTIVE");
            productRepository.save(product);
            result.put("message", "Product has transaction history and cannot be permanently deleted. It has been marked as INACTIVE.");
            result.put("type", "soft_delete");
        } else {
            try {
                productRepository.delete(product);
                productRepository.flush(); // flush immediately so FK violations are caught here
                result.put("message", "Product permanently deleted.");
                result.put("type", "hard_delete");
            } catch (Exception ex) {
                // Fallback: unexpected FK reference -> soft-delete
                product.setStatus("INACTIVE");
                productRepository.save(product);
                result.put("message", "Product is referenced by other records and cannot be permanently deleted. It has been marked as INACTIVE.");
                result.put("type", "soft_delete");
            }
        }

        return result;
    }

    public List<Product> getLowStockProducts() {
        return productRepository.findLowStockProducts();
    }
}
