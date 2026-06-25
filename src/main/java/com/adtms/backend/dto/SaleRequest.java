package com.adtms.backend.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class SaleRequest {
    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotNull(message = "Sale date is required")
    private LocalDate saleDate;

    @NotEmpty(message = "Sale must contain at least one item")
    private List<SaleItemRequest> items;

    private BigDecimal discount;
    private BigDecimal gst;
    private BigDecimal transportCharges;

    @NotNull(message = "Payment mode is required")
    private String paymentMode; // CASH, UPI, BANK_TRANSFER, CREDIT

    // Vehicle / Transport Details (optional)
    private String vehicleNumber;
    private String driverName;
    private String driverNumber;
}
