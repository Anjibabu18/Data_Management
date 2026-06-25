package com.adtms.backend.service;

import com.adtms.backend.dto.PurchaseItemRequest;
import com.adtms.backend.dto.PurchaseRequest;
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
public class PurchaseService {

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    public Page<Purchase> getPurchases(LocalDate start, LocalDate end, Pageable pageable) {
        if (start != null && end != null) {
            return purchaseRepository.findByPurchaseDateBetween(start, end, pageable);
        }
        return purchaseRepository.findAll(pageable);
    }

    public Purchase getPurchaseById(Long id) {
        return purchaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found with id: " + id));
    }

    @Transactional
    public Purchase savePurchase(PurchaseRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.getSupplierId()));

        // Generate Purchase Number: PUR-yyyyMMdd-XXXX
        LocalDate date = request.getPurchaseDate();
        String dateStr = date.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long todayCount = purchaseRepository.countByPurchaseDate(date);
        String purchaseNumber = String.format("PUR-%s-%04d", dateStr, todayCount + 1);

        BigDecimal subtotal = BigDecimal.ZERO;

        Purchase purchase = Purchase.builder()
                .purchaseNumber(purchaseNumber)
                .purchaseDate(date)
                .supplier(supplier)
                .paymentMode(request.getPaymentMode())
                .status("ACTIVE")
                .discount(request.getDiscount() != null ? request.getDiscount() : BigDecimal.ZERO)
                .gst(request.getGst() != null ? request.getGst() : BigDecimal.ZERO)
                .build();

        for (PurchaseItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + itemReq.getProductId()));

            BigDecimal requestQty = itemReq.getQuantity();
            BigDecimal addQty = requestQty;
            if (product.getLooseUnit() != null && product.getLooseUnit().equalsIgnoreCase(itemReq.getUnit())) {
                if (product.getConversionFactor() == null || product.getConversionFactor().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Product '" + product.getName() + "' does not have a valid conversion factor.");
                }
                addQty = requestQty.divide(product.getConversionFactor(), 3, java.math.RoundingMode.HALF_UP);
            }

            BigDecimal amount = itemReq.getPurchasePrice().multiply(requestQty);
            subtotal = subtotal.add(amount);

            PurchaseItem item = PurchaseItem.builder()
                    .product(product)
                    .quantity(requestQty)
                    .unit(itemReq.getUnit())
                    .purchasePrice(itemReq.getPurchasePrice())
                    .amount(amount)
                    .build();

            purchase.addPurchaseItem(item);

            // Update Product stock
            product.setCurrentStock(product.getCurrentStock().add(addQty));
            productRepository.save(product);

            // Log Stock Movement
            StockMovement movement = StockMovement.builder()
                    .product(product)
                    .type("PURCHASE")
                    .quantity(addQty)
                    .notes("Purchase entry: " + purchaseNumber + " (" + requestQty + " " + itemReq.getUnit() + ")")
                    .build();
            stockMovementRepository.save(movement);
        }

        purchase.setSubtotal(subtotal);
        BigDecimal grandTotal = subtotal.subtract(purchase.getDiscount()).add(purchase.getGst());
        purchase.setGrandTotal(grandTotal);

        Purchase savedPurchase = purchaseRepository.save(purchase);

        // Update Supplier outstanding balance if paymentMode is CREDIT
        if ("CREDIT".equalsIgnoreCase(request.getPaymentMode())) {
            supplier.setOutstandingBalance(supplier.getOutstandingBalance().add(grandTotal));
            supplierRepository.save(supplier);
        }

        return savedPurchase;
    }

    @Transactional
    public Purchase cancelPurchase(Long id) {
        Purchase purchase = getPurchaseById(id);
        if ("CANCELLED".equalsIgnoreCase(purchase.getStatus())) {
            throw new BadRequestException("Purchase is already cancelled");
        }

        purchase.setStatus("CANCELLED");

        // Revert product stock and log stock movement
        for (PurchaseItem item : purchase.getPurchaseItems()) {
            Product product = item.getProduct();
            BigDecimal subtractQty = item.getQuantity();
            if (product.getLooseUnit() != null && product.getLooseUnit().equalsIgnoreCase(item.getUnit())) {
                subtractQty = subtractQty.divide(product.getConversionFactor(), 3, java.math.RoundingMode.HALF_UP);
            }
            product.setCurrentStock(product.getCurrentStock().subtract(subtractQty));
            productRepository.save(product);

            StockMovement movement = StockMovement.builder()
                    .product(product)
                    .type("ADJUSTMENT")
                    .quantity(subtractQty.negate())
                    .notes("Cancelled Purchase: " + purchase.getPurchaseNumber())
                    .build();
            stockMovementRepository.save(movement);
        }

        // Revert Supplier outstanding balance if paymentMode is CREDIT
        if ("CREDIT".equalsIgnoreCase(purchase.getPaymentMode())) {
            Supplier supplier = purchase.getSupplier();
            supplier.setOutstandingBalance(supplier.getOutstandingBalance().subtract(purchase.getGrandTotal()));
            supplierRepository.save(supplier);
        }

        return purchaseRepository.save(purchase);
    }

    /**
     * Permanently deletes a purchase record.
     * - If ACTIVE: first reverts stock and supplier balance, then deletes.
     * - If CANCELLED: deletes directly (stock already reverted).
     * Only ADMIN should call this.
     */
    @Transactional
    public void deletePurchase(Long id) {
        Purchase purchase = getPurchaseById(id);

        // If still ACTIVE, revert stock/balance before deletion
        if ("ACTIVE".equalsIgnoreCase(purchase.getStatus())) {
            for (PurchaseItem item : purchase.getPurchaseItems()) {
                Product product = item.getProduct();
                BigDecimal subtractQty = item.getQuantity();
                if (product.getLooseUnit() != null && product.getLooseUnit().equalsIgnoreCase(item.getUnit())) {
                    subtractQty = subtractQty.divide(product.getConversionFactor(), 3, java.math.RoundingMode.HALF_UP);
                }
                BigDecimal finalStock = product.getCurrentStock().subtract(subtractQty);
                if (finalStock.compareTo(BigDecimal.ZERO) < 0) {
                    finalStock = BigDecimal.ZERO;
                }
                product.setCurrentStock(finalStock);
                productRepository.save(product);
            }

            if ("CREDIT".equalsIgnoreCase(purchase.getPaymentMode())) {
                Supplier supplier = purchase.getSupplier();
                supplier.setOutstandingBalance(
                    supplier.getOutstandingBalance().subtract(purchase.getGrandTotal())
                );
                supplierRepository.save(supplier);
            }
        }

        // Delete stock movement records for this purchase first
        List<StockMovement> movements = stockMovementRepository.findByNotesContaining(purchase.getPurchaseNumber());
        stockMovementRepository.deleteAll(movements);

        // Then delete the purchase (cascade removes purchase_items)
        purchaseRepository.delete(purchase);
    }
}
