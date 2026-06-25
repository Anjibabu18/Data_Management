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
public class PurchaseRequest {
    @NotNull(message = "Supplier ID is required")
    private Long supplierId;

    @NotNull(message = "Purchase date is required")
    private LocalDate purchaseDate;

    @NotEmpty(message = "Purchase must contain at least one item")
    private List<PurchaseItemRequest> items;

    private BigDecimal discount;
    private BigDecimal gst;

    @NotNull(message = "Payment mode is required")
    private String paymentMode; // CASH, UPI, BANK_TRANSFER, CREDIT
}
