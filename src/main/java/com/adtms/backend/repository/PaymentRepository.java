package com.adtms.backend.repository;

import com.adtms.backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByPaymentTypeAndEntityId(String paymentType, Long entityId);
    List<Payment> findByPaymentDateBetween(LocalDateTime start, LocalDateTime end);
}
