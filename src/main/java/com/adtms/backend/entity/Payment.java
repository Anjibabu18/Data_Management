package com.adtms.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_type", nullable = false, length = 30)
    private String paymentType; // RECEIVABLE (from customer), PAYABLE (to supplier)

    @Column(name = "entity_id", nullable = false)
    private Long entityId; // Customer ID or Supplier ID

    @Column(name = "entity_name", length = 100)
    private String entityName; // Customer Name or Supplier Name

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_date", nullable = false)
    private LocalDateTime paymentDate;

    @Column(name = "payment_mode", nullable = false, length = 30)
    private String paymentMode; // CASH, UPI, BANK_TRANSFER

    @Column(name = "reference_number", length = 50)
    private String referenceNumber;

    @PrePersist
    protected void onCreate() {
        paymentDate = LocalDateTime.now();
    }
}
