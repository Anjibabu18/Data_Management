package com.adtms.backend.controller;

import com.adtms.backend.dto.PaymentRequest;
import com.adtms.backend.entity.Payment;
import com.adtms.backend.service.AccountsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class AccountsController {

    @Autowired
    private AccountsService accountsService;

    @GetMapping("/payments")
    public ResponseEntity<List<Payment>> getAllPayments() {
        return ResponseEntity.ok(accountsService.getAllPayments());
    }

    @GetMapping("/payments/{type}/{entityId}")
    public ResponseEntity<List<Payment>> getPaymentsByEntity(@PathVariable String type, @PathVariable Long entityId) {
        return ResponseEntity.ok(accountsService.getPaymentsByEntity(type, entityId));
    }

    @PostMapping("/collect")
    public ResponseEntity<Payment> recordCustomerCollection(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(accountsService.recordCustomerCollection(request));
    }

    @PostMapping("/pay")
    public ResponseEntity<Payment> recordSupplierPayout(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(accountsService.recordSupplierPayout(request));
    }
}
