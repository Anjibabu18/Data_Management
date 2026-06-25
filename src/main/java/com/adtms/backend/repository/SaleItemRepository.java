package com.adtms.backend.repository;

import com.adtms.backend.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    @Query("SELECT COUNT(si) > 0 FROM SaleItem si WHERE si.product.id = :productId")
    boolean existsByProductId(@Param("productId") Long productId);
}
