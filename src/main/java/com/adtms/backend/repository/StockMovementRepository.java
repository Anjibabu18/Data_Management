package com.adtms.backend.repository;

import com.adtms.backend.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByProductId(Long productId);

    List<StockMovement> findByNotesContaining(String notes);

    List<StockMovement> findByMovementDateBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT COUNT(sm) > 0 FROM StockMovement sm WHERE sm.product.id = :productId")
    boolean existsByProductId(@Param("productId") Long productId);
}
