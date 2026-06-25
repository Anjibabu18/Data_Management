package com.adtms.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 30)
    private String type; // PURCHASE, SALE, ADJUSTMENT

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity; // positive for addition, negative for subtraction

    @Column(name = "movement_date", nullable = false)
    private LocalDateTime movementDate;

    @Column(length = 255)
    private String notes;

    @PrePersist
    protected void onCreate() {
        movementDate = LocalDateTime.now();
    }
}
