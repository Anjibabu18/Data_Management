package com.adtms.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class DashboardSummary {
    private BigDecimal todayPurchases;
    private BigDecimal todaySales;
    private BigDecimal totalStockValue;
    private Long totalCustomers;
    private Long totalSuppliers;
    private BigDecimal pendingReceivables;
    private BigDecimal pendingPayables;
    private BigDecimal profitLoss;
}
