package com.adtms.backend.repository;

import com.adtms.backend.entity.Sale;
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
public interface SaleRepository extends JpaRepository<Sale, Long> {
    Optional<Sale> findByInvoiceNumber(String invoiceNumber);
    
    Page<Sale> findBySaleDateBetween(LocalDate start, LocalDate end, Pageable pageable);
    
    List<Sale> findBySaleDateBetween(LocalDate start, LocalDate end);
    
    List<Sale> findByCustomerId(Long customerId);
    
    long countBySaleDate(LocalDate date);

    @Query("SELECT SUM(s.grandTotal) FROM Sale s WHERE s.saleDate = :date AND s.status = 'ACTIVE'")
    BigDecimal calculateTotalSalesByDate(@Param("date") LocalDate date);
}
