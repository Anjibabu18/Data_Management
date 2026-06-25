package com.adtms.backend.service;

import com.adtms.backend.dto.DashboardSummary;
import com.adtms.backend.entity.*;
import com.adtms.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    public DashboardSummary getSummary() {
        LocalDate today = LocalDate.now();

        // 1. Today's Purchases
        BigDecimal todayPurchases = purchaseRepository.calculateTotalPurchasesByDate(today);
        if (todayPurchases == null) todayPurchases = BigDecimal.ZERO;

        // 2. Today's Sales
        BigDecimal todaySales = saleRepository.calculateTotalSalesByDate(today);
        if (todaySales == null) todaySales = BigDecimal.ZERO;

        // 3. Total Stock Value = SUM(currentStock * purchasePrice)
        BigDecimal totalStockValue = productRepository.findAll().stream()
                .map(p -> p.getPurchasePrice().multiply(p.getCurrentStock()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 4. Total Customers & Suppliers
        long totalCustomers = customerRepository.count();
        long totalSuppliers = supplierRepository.count();

        // 5. Pending Receivables & Payables
        BigDecimal pendingReceivables = customerRepository.findAll().stream()
                .map(Customer::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingPayables = supplierRepository.findAll().stream()
                .map(Supplier::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 6. Gross Profit/Loss = SUM((item.sellingPrice - product.purchasePrice) * item.quantity)
        BigDecimal profitLoss = BigDecimal.ZERO;
        List<Sale> allActiveSales = saleRepository.findAll().stream()
                .filter(s -> "ACTIVE".equalsIgnoreCase(s.getStatus()))
                .collect(Collectors.toList());

        for (Sale sale : allActiveSales) {
            for (SaleItem item : sale.getSaleItems()) {
                BigDecimal cost = item.getProduct().getPurchasePrice();
                BigDecimal profitPerItem = item.getSellingPrice().subtract(cost);
                BigDecimal totalItemProfit = profitPerItem.multiply(item.getQuantity());
                profitLoss = profitLoss.add(totalItemProfit);
            }
            if (sale.getTransportCharges() != null) {
                profitLoss = profitLoss.subtract(sale.getTransportCharges());
            }
        }

        return DashboardSummary.builder()
                .todayPurchases(todayPurchases)
                .todaySales(todaySales)
                .totalStockValue(totalStockValue)
                .totalCustomers(totalCustomers)
                .totalSuppliers(totalSuppliers)
                .pendingReceivables(pendingReceivables)
                .pendingPayables(pendingPayables)
                .profitLoss(profitLoss)
                .build();
    }

    public Map<String, Object> getChartsData() {
        Map<String, Object> charts = new HashMap<>();
        LocalDate today = LocalDate.now();

        // 1. Daily Sales & Purchases Trend (Last 7 days)
        List<Map<String, Object>> dailyTrends = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            BigDecimal salesVal = saleRepository.calculateTotalSalesByDate(date);
            BigDecimal purchVal = purchaseRepository.calculateTotalPurchasesByDate(date);
            
            Map<String, Object> trendItem = new HashMap<>();
            trendItem.put("date", date.toString());
            trendItem.put("sales", salesVal != null ? salesVal : BigDecimal.ZERO);
            trendItem.put("purchases", purchVal != null ? purchVal : BigDecimal.ZERO);
            dailyTrends.add(trendItem);
        }
        charts.put("dailyTrends", dailyTrends);

        // 2. Monthly Sales (Current Year)
        // For local simplicity, we group current year sales by month
        List<Map<String, Object>> monthlySales = new ArrayList<>();
        List<Sale> yearSales = saleRepository.findAll().stream()
                .filter(s -> "ACTIVE".equalsIgnoreCase(s.getStatus()) && s.getSaleDate().getYear() == today.getYear())
                .collect(Collectors.toList());

        Map<String, BigDecimal> monthMap = new LinkedHashMap<>();
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        for (String m : months) {
            monthMap.put(m, BigDecimal.ZERO);
        }

        for (Sale sale : yearSales) {
            String monthName = months[sale.getSaleDate().getMonthValue() - 1];
            monthMap.put(monthName, monthMap.get(monthName).add(sale.getGrandTotal()));
        }

        for (Map.Entry<String, BigDecimal> entry : monthMap.entrySet()) {
            Map<String, Object> mItem = new HashMap<>();
            mItem.put("month", entry.getKey());
            mItem.put("sales", entry.getValue());
            monthlySales.add(mItem);
        }
        charts.put("monthlySales", monthlySales);

        // 3. Top Selling Products (by Quantity sold)
        Map<String, BigDecimal> productSalesQty = new HashMap<>();
        List<Sale> activeSalesForTop = saleRepository.findAll().stream()
                .filter(s -> "ACTIVE".equalsIgnoreCase(s.getStatus()))
                .collect(Collectors.toList());

        for (Sale sale : activeSalesForTop) {
            for (SaleItem item : sale.getSaleItems()) {
                String name = item.getProduct().getName();
                productSalesQty.put(name, productSalesQty.getOrDefault(name, BigDecimal.ZERO).add(item.getQuantity()));
            }
        }

        List<Map<String, Object>> topProducts = productSalesQty.entrySet().stream()
                .map(e -> {
                    Map<String, Object> pItem = new HashMap<>();
                    pItem.put("name", e.getKey());
                    pItem.put("quantity", e.getValue());
                    return pItem;
                })
                .sorted((a, b) -> ((BigDecimal) b.get("quantity")).compareTo((BigDecimal) a.get("quantity")))
                .limit(5)
                .collect(Collectors.toList());
        charts.put("topProducts", topProducts);

        // 4. Stock Summary by Category
        Map<String, BigDecimal> stockByCategory = new HashMap<>();
        List<Product> products = productRepository.findAll().stream()
                .filter(p -> "ACTIVE".equalsIgnoreCase(p.getStatus()))
                .collect(Collectors.toList());

        for (Product product : products) {
            String catName = product.getCategory().getName();
            stockByCategory.put(catName, stockByCategory.getOrDefault(catName, BigDecimal.ZERO).add(product.getCurrentStock()));
        }

        List<Map<String, Object>> stockSummary = stockByCategory.entrySet().stream()
                .map(e -> {
                    Map<String, Object> cItem = new HashMap<>();
                    cItem.put("category", e.getKey());
                    cItem.put("stock", e.getValue());
                    return cItem;
                })
                .collect(Collectors.toList());
        charts.put("stockSummary", stockSummary);

        return charts;
    }
}
