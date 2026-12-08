package com.example.invoicechecker.repository;

import com.example.invoicechecker.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByVendorAndInvoiceNumberAndTotal(String vendor, String invoiceNumber, Double total);
}
