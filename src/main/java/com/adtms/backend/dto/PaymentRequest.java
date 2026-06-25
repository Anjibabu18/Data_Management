package com.adtms.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
public class PaymentRequest {
    @NotNull(message = "Entity ID is required")
    private Long entityId; // Customer ID or Supplier ID

    @NotNull(message = "Payment amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotBlank(message = "Payment mode is required")
    private String paymentMode; // CASH, UPI, BANK_TRANSFER

    private String referenceNumber;
}
