package com.adtms.backend.repository;

import com.adtms.backend.entity.PurchaseItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PurchaseItemRepository extends JpaRepository<PurchaseItem, Long> {

    @Query("SELECT COUNT(pi) > 0 FROM PurchaseItem pi WHERE pi.product.id = :productId")
    boolean existsByProductId(@Param("productId") Long productId);
}
