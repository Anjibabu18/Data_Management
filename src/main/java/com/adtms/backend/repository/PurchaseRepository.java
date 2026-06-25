package com.adtms.backend.repository;

import com.adtms.backend.entity.Purchase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    Optional<Purchase> findByPurchaseNumber(String purchaseNumber);
    
    Page<Purchase> findByPurchaseDateBetween(LocalDate start, LocalDate end, Pageable pageable);
    
    List<Purchase> findByPurchaseDateBetween(LocalDate start, LocalDate end);
    
    List<Purchase> findBySupplierId(Long supplierId);
    
    long countByPurchaseDate(LocalDate date);

    @Query("SELECT SUM(p.grandTotal) FROM Purchase p WHERE p.purchaseDate = :date AND p.status = 'ACTIVE'")
    BigDecimal calculateTotalPurchasesByDate(@Param("date") LocalDate date);
}
