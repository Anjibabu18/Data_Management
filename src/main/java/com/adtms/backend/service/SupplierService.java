package com.adtms.backend.service;

import com.adtms.backend.dto.LedgerEntry;
import com.adtms.backend.entity.Supplier;
import com.adtms.backend.entity.Payment;
import com.adtms.backend.entity.Purchase;
import com.adtms.backend.exception.ResourceNotFoundException;
import com.adtms.backend.repository.SupplierRepository;
import com.adtms.backend.repository.PaymentRepository;
import com.adtms.backend.repository.PurchaseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class SupplierService {

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    public Page<Supplier> getSuppliers(String search, Pageable pageable) {
        if (search != null && !search.isBlank()) {
            return supplierRepository.findByNameContainingIgnoreCase(search, pageable);
        }
        return supplierRepository.findAll(pageable);
    }

    public List<Supplier> getAllSuppliers() {
        return supplierRepository.findAll();
    }

    public Supplier getSupplierById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
    }

    public Supplier createSupplier(Supplier supplier) {
        if (supplier.getOutstandingBalance() == null) {
            supplier.setOutstandingBalance(BigDecimal.ZERO);
        }
        return supplierRepository.save(supplier);
    }

    public Supplier updateSupplier(Long id, Supplier supplierDetails) {
        Supplier supplier = getSupplierById(id);
        supplier.setName(supplierDetails.getName());
        supplier.setMobile(supplierDetails.getMobile());
        supplier.setEmail(supplierDetails.getEmail());
        supplier.setGst(supplierDetails.getGst());
        supplier.setAddress(supplierDetails.getAddress());
        return supplierRepository.save(supplier);
    }

    public void deleteSupplier(Long id) {
        Supplier supplier = getSupplierById(id);
        supplierRepository.delete(supplier);
    }

    public List<LedgerEntry> getSupplierLedger(Long supplierId) {
        Supplier supplier = getSupplierById(supplierId);

        List<Purchase> purchases = purchaseRepository.findBySupplierId(supplierId);
        List<Payment> payments = paymentRepository.findByPaymentTypeAndEntityId("PAYABLE", supplierId);

        List<LedgerEntry> entries = new ArrayList<>();

        // Map purchases as DEBITs (We owe supplier, increasing our outstanding balance to them)
        for (Purchase purchase : purchases) {
            if ("ACTIVE".equalsIgnoreCase(purchase.getStatus())) {
                entries.add(LedgerEntry.builder()
                        .date(purchase.getPurchaseDate().atStartOfDay())
                        .description("Purchase Restock (" + purchase.getPurchaseNumber() + ")")
                        .type("DEBIT")
                        .amount(purchase.getGrandTotal())
                        .build());
            } else {
                entries.add(LedgerEntry.builder()
                        .date(purchase.getPurchaseDate().atStartOfDay())
                        .description("Cancelled Purchase (" + purchase.getPurchaseNumber() + ")")
                        .type("CANCELLED")
                        .amount(purchase.getGrandTotal())
                        .build());
            }
        }

        // Map payments as CREDITs (We pay supplier, reducing our outstanding balance to them)
        for (Payment payment : payments) {
            entries.add(LedgerEntry.builder()
                    .date(payment.getPaymentDate())
                    .description("Payment Paid - " + payment.getPaymentMode() + 
                                 (payment.getReferenceNumber() != null ? " (" + payment.getReferenceNumber() + ")" : ""))
                    .type("CREDIT")
                    .amount(payment.getAmount())
                    .build());
        }

        // Sort by date
        entries.sort(Comparator.comparing(LedgerEntry::getDate));

        // Compute running balance
        BigDecimal runningBalance = BigDecimal.ZERO;
        for (LedgerEntry entry : entries) {
            if ("DEBIT".equals(entry.getType())) {
                runningBalance = runningBalance.add(entry.getAmount());
            } else if ("CREDIT".equals(entry.getType())) {
                runningBalance = runningBalance.subtract(entry.getAmount());
            }
            entry.setBalance(runningBalance);
        }

        return entries;
    }
}
