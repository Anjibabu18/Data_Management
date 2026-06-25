package com.adtms.backend.service;

import com.adtms.backend.dto.LedgerEntry;
import com.adtms.backend.entity.Customer;
import com.adtms.backend.entity.Payment;
import com.adtms.backend.entity.Sale;
import com.adtms.backend.exception.ResourceNotFoundException;
import com.adtms.backend.repository.CustomerRepository;
import com.adtms.backend.repository.PaymentRepository;
import com.adtms.backend.repository.SaleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class CustomerService {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    public Page<Customer> getCustomers(String search, Pageable pageable) {
        if (search != null && !search.isBlank()) {
            return customerRepository.findByNameContainingIgnoreCase(search, pageable);
        }
        return customerRepository.findAll(pageable);
    }

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    public Customer createCustomer(Customer customer) {
        if (customer.getOutstandingBalance() == null) {
            customer.setOutstandingBalance(BigDecimal.ZERO);
        }
        return customerRepository.save(customer);
    }

    public Customer updateCustomer(Long id, Customer customerDetails) {
        Customer customer = getCustomerById(id);
        customer.setName(customerDetails.getName());
        customer.setMobile(customerDetails.getMobile());
        customer.setEmail(customerDetails.getEmail());
        customer.setGst(customerDetails.getGst());
        customer.setAddress(customerDetails.getAddress());
        return customerRepository.save(customer);
    }

    public void deleteCustomer(Long id) {
        Customer customer = getCustomerById(id);
        customerRepository.delete(customer);
    }

    public List<LedgerEntry> getCustomerLedger(Long customerId) {
        Customer customer = getCustomerById(customerId);

        List<Sale> sales = saleRepository.findByCustomerId(customerId);
        List<Payment> payments = paymentRepository.findByPaymentTypeAndEntityId("RECEIVABLE", customerId);

        List<LedgerEntry> entries = new ArrayList<>();

        // Map sales as DEBITs (Customer owes us, increasing their outstanding balance)
        for (Sale sale : sales) {
            if ("ACTIVE".equalsIgnoreCase(sale.getStatus())) {
                entries.add(LedgerEntry.builder()
                        .date(sale.getSaleDate().atStartOfDay())
                        .description("Invoice Sale (" + sale.getInvoiceNumber() + ")")
                        .type("DEBIT")
                        .amount(sale.getGrandTotal())
                        .build());
            } else {
                entries.add(LedgerEntry.builder()
                        .date(sale.getSaleDate().atStartOfDay())
                        .description("Cancelled Sale (" + sale.getInvoiceNumber() + ")")
                        .type("CANCELLED")
                        .amount(sale.getGrandTotal())
                        .build());
            }
        }

        // Map payments as CREDITs (Customer pays us, reducing their outstanding balance)
        for (Payment payment : payments) {
            entries.add(LedgerEntry.builder()
                    .date(payment.getPaymentDate())
                    .description("Payment Received - " + payment.getPaymentMode() + 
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
