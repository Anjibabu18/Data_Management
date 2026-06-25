package com.adtms.backend.service;

import com.adtms.backend.dto.SaleItemRequest;
import com.adtms.backend.dto.SaleRequest;
import com.adtms.backend.entity.*;
import com.adtms.backend.exception.BadRequestException;
import com.adtms.backend.exception.ResourceNotFoundException;
import com.adtms.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class SaleService {

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private NotificationService notificationService;

    public Page<Sale> getSales(LocalDate start, LocalDate end, Pageable pageable) {
        if (start != null && end != null) {
            return saleRepository.findBySaleDateBetween(start, end, pageable);
        }
        return saleRepository.findAll(pageable);
    }

    public Sale getSaleById(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with id: " + id));
    }

    @Transactional
    public Sale saveSale(SaleRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + request.getCustomerId()));

        // Generate Invoice Number: INV-yyyyMMdd-XXXX
        LocalDate date = request.getSaleDate();
        String dateStr = date.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long todayCount = saleRepository.countBySaleDate(date);
        String invoiceNumber = String.format("INV-%s-%04d", dateStr, todayCount + 1);

        BigDecimal subtotal = BigDecimal.ZERO;

        Sale sale = Sale.builder()
                .invoiceNumber(invoiceNumber)
                .saleDate(date)
                .customer(customer)
                .paymentMode(request.getPaymentMode())
                .status("ACTIVE")
                .discount(request.getDiscount() != null ? request.getDiscount() : BigDecimal.ZERO)
                .gst(request.getGst() != null ? request.getGst() : BigDecimal.ZERO)
                .transportCharges(request.getTransportCharges() != null ? request.getTransportCharges() : BigDecimal.ZERO)
                .vehicleNumber(request.getVehicleNumber())
                .driverName(request.getDriverName())
                .driverNumber(request.getDriverNumber())
                .build();

        for (SaleItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + itemReq.getProductId()));

            BigDecimal requestQty = itemReq.getQuantity();
            BigDecimal deductQty = requestQty;
            if (product.getLooseUnit() != null && product.getLooseUnit().equalsIgnoreCase(itemReq.getUnit())) {
                if (product.getConversionFactor() == null || product.getConversionFactor().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Product '" + product.getName() + "' does not have a valid conversion factor.");
                }
                deductQty = requestQty.divide(product.getConversionFactor(), 3, java.math.RoundingMode.HALF_UP);
            }

            // Stock Check
            if (product.getCurrentStock().compareTo(deductQty) < 0) {
                throw new BadRequestException("Insufficient stock for product '" + product.getName() + 
                                            "'. Available: " + product.getCurrentStock() + " " + product.getUnit() + 
                                            ", Requested: " + requestQty + " " + itemReq.getUnit());
            }

            BigDecimal amount = itemReq.getSellingPrice().multiply(requestQty);
            subtotal = subtotal.add(amount);

            SaleItem item = SaleItem.builder()
                    .product(product)
                    .quantity(requestQty)
                    .unit(itemReq.getUnit())
                    .sellingPrice(itemReq.getSellingPrice())
                    .amount(amount)
                    .build();

            sale.addSaleItem(item);

            // Deduct stock
            product.setCurrentStock(product.getCurrentStock().subtract(deductQty));
            productRepository.save(product);

            // Log Stock Movement
            StockMovement movement = StockMovement.builder()
                    .product(product)
                    .type("SALE")
                    .quantity(deductQty.negate())
                    .notes("Sale invoice: " + invoiceNumber + " (" + requestQty + " " + itemReq.getUnit() + ")")
                    .build();
            stockMovementRepository.save(movement);

            // Low Stock Verification / Alert
            if (product.getMinimumStockAlert() != null &&
                    product.getCurrentStock().compareTo(product.getMinimumStockAlert()) <= 0) {
                notificationService.createLowStockAlert(product);
            }
        }

        sale.setSubtotal(subtotal);
        BigDecimal grandTotal = subtotal.subtract(sale.getDiscount()).add(sale.getGst()).add(sale.getTransportCharges());
        sale.setGrandTotal(grandTotal);

        Sale savedSale = saleRepository.save(sale);

        // Update Customer outstanding balance if paymentMode is CREDIT
        if ("CREDIT".equalsIgnoreCase(request.getPaymentMode())) {
            customer.setOutstandingBalance(customer.getOutstandingBalance().add(grandTotal));
            customerRepository.save(customer);
        }

        return savedSale;
    }

    @Transactional
    public Sale cancelSale(Long id) {
        Sale sale = getSaleById(id);
        if ("CANCELLED".equalsIgnoreCase(sale.getStatus())) {
            throw new BadRequestException("Sale is already cancelled");
        }

        sale.setStatus("CANCELLED");

        // Revert product stock and log stock movement
        for (SaleItem item : sale.getSaleItems()) {
            Product product = item.getProduct();
            BigDecimal addQty = item.getQuantity();
            if (product.getLooseUnit() != null && product.getLooseUnit().equalsIgnoreCase(item.getUnit())) {
                addQty = addQty.divide(product.getConversionFactor(), 3, java.math.RoundingMode.HALF_UP);
            }
            product.setCurrentStock(product.getCurrentStock().add(addQty));
            productRepository.save(product);

            StockMovement movement = StockMovement.builder()
                    .product(product)
                    .type("ADJUSTMENT")
                    .quantity(addQty)
                    .notes("Cancelled Sale: " + sale.getInvoiceNumber())
                    .build();
            stockMovementRepository.save(movement);
        }

        // Revert Customer outstanding balance if paymentMode is CREDIT
        if ("CREDIT".equalsIgnoreCase(sale.getPaymentMode())) {
            Customer customer = sale.getCustomer();
            customer.setOutstandingBalance(customer.getOutstandingBalance().subtract(sale.getGrandTotal()));
            customerRepository.save(customer);
        }

        return saleRepository.save(sale);
    }

    /**
     * Permanently deletes a sale record.
     * - If ACTIVE: first reverts stock and customer balance, then deletes.
     * - If CANCELLED: deletes directly (stock already reverted).
     * Only ADMIN should call this.
     */
    @Transactional
    public void deleteSale(Long id) {
        Sale sale = getSaleById(id);

        // If still ACTIVE, revert stock/balance before deletion
        if ("ACTIVE".equalsIgnoreCase(sale.getStatus())) {
            for (SaleItem item : sale.getSaleItems()) {
                Product product = item.getProduct();
                BigDecimal addQty = item.getQuantity();
                if (product.getLooseUnit() != null && product.getLooseUnit().equalsIgnoreCase(item.getUnit())) {
                    addQty = addQty.divide(product.getConversionFactor(), 3, java.math.RoundingMode.HALF_UP);
                }
                product.setCurrentStock(product.getCurrentStock().add(addQty));
                productRepository.save(product);
            }

            if ("CREDIT".equalsIgnoreCase(sale.getPaymentMode())) {
                Customer customer = sale.getCustomer();
                customer.setOutstandingBalance(
                    customer.getOutstandingBalance().subtract(sale.getGrandTotal())
                );
                customerRepository.save(customer);
            }
        }

        // Delete stock movement records for this sale first
        List<StockMovement> movements = stockMovementRepository.findByNotesContaining(sale.getInvoiceNumber());
        stockMovementRepository.deleteAll(movements);

        // Then delete the sale (cascade removes sale_items)
        saleRepository.delete(sale);
    }
}
