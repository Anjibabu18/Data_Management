package com.adtms.backend.repository;

import com.adtms.backend.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    
    boolean existsByProductCode(String productCode);

    Page<Product> findByNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(String name, String code, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.currentStock <= p.minimumStockAlert AND p.status = 'ACTIVE'")
    List<Product> findLowStockProducts();

    @Query("SELECT COUNT(p) FROM Product p WHERE p.currentStock <= p.minimumStockAlert AND p.status = 'ACTIVE'")
    long countLowStockProducts();
}
