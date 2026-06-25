package com.adtms.backend.service;

import com.adtms.backend.dto.PaymentRequest;
import com.adtms.backend.entity.Customer;
import com.adtms.backend.entity.Payment;
import com.adtms.backend.entity.Supplier;
import com.adtms.backend.exception.BadRequestException;
import com.adtms.backend.exception.ResourceNotFoundException;
import com.adtms.backend.repository.CustomerRepository;
import com.adtms.backend.repository.PaymentRepository;
import com.adtms.backend.repository.SupplierRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class AccountsService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    public List<Payment> getPaymentsByEntity(String type, Long entityId) {
        return paymentRepository.findByPaymentTypeAndEntityId(type.toUpperCase(), entityId);
    }

    @Transactional
    public Payment recordCustomerCollection(PaymentRequest request) {
        Customer customer = customerRepository.findById(request.getEntityId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + request.getEntityId()));

        // Log payment
        Payment payment = Payment.builder()
                .paymentType("RECEIVABLE")
                .entityId(customer.getId())
                .entityName(customer.getName())
                .amount(request.getAmount())
                .paymentMode(request.getPaymentMode())
                .referenceNumber(request.getReferenceNumber())
                .build();

        Payment savedPayment = paymentRepository.save(payment);

        // Deduct from customer outstanding balance
        customer.setOutstandingBalance(customer.getOutstandingBalance().subtract(request.getAmount()));
        customerRepository.save(customer);

        return savedPayment;
    }

    @Transactional
    public Payment recordSupplierPayout(PaymentRequest request) {
        Supplier supplier = supplierRepository.findById(request.getEntityId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.getEntityId()));

        // Log payment
        Payment payment = Payment.builder()
                .paymentType("PAYABLE")
                .entityId(supplier.getId())
                .entityName(supplier.getName())
                .amount(request.getAmount())
                .paymentMode(request.getPaymentMode())
                .referenceNumber(request.getReferenceNumber())
                .build();

        Payment savedPayment = paymentRepository.save(payment);

        // Deduct from supplier outstanding balance
        supplier.setOutstandingBalance(supplier.getOutstandingBalance().subtract(request.getAmount()));
        supplierRepository.save(supplier);

        return savedPayment;
    }
}
