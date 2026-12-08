package com.example.invoicechecker.service;

import com.example.invoicechecker.model.*;
import com.example.invoicechecker.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepo;
    private final AuditLogRepository auditRepo;
    private final ExtractionService extraction;

    public InvoiceService(InvoiceRepository invoiceRepo, AuditLogRepository auditRepo, ExtractionService extraction) {
        this.invoiceRepo = invoiceRepo;
        this.auditRepo = auditRepo;
        this.extraction = extraction;
    }

    // --- FIX FOR TEST 4 ---
    private String normalizeVendor(String name) {
        if (name == null) return "";
        return name.toLowerCase()
                   .replace(".", "")
                   .replace(",", "")
                   .replaceAll("\\s+", " ")
                   .trim();
    }

    private String normalizeInvoiceNo(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase().replaceAll("[\\s\\-]", "");
    }

    public Invoice process(MultipartFile file) throws Exception {
        String text = extraction.extractText(file);

        // --- Regex Extraction - FLEXIBLE ---
        String vendor = extraction.find(Pattern.compile("(?i)Vendor\\s*[:\\-]?\\s*(.+)"), text);
        if (vendor == null) vendor = extraction.find(Pattern.compile("(?i)From\\s*[:\\-]?\\s*(.+)"), text);
        if (vendor == null && text.length() > 0) {
            String[] lines = text.split("\\n");
            for (String l : lines) { if (l.trim().length() > 3) { vendor = l.trim(); break; } }
        }

        String invNo = extraction.find(Pattern.compile("(?i)Invoice\\s*(?:No|Number|#|No\\.)\\s*[:\\-#\\s]*([A-Z0-9\\-\\/]+)"), text);
        String invDate = extraction.find(Pattern.compile("(?i)(?:Invoice\\s*Date|Date)\\s*[:\\-]?\\s*([0-9]{1,2}[\\/\\-][0-9]{1,2}[\\/\\-][0-9]{2,4})"), text);
        String dueDate = extraction.find(Pattern.compile("(?i)Due\\s*Date\\s*[:\\-]?\\s*([0-9]{1,2}[\\/\\-][0-9]{1,2}[\\/\\-][0-9]{2,4})"), text);

        Double subtotal = extraction.findAmount(Pattern.compile("(?i)Subtotal\\s*[:\\-]?\\s*£?\\s*([0-9,]+(?:\\.\\d{2})?)"), text);
        Double tax = extraction.findAmount(Pattern.compile("(?i)(?:VAT|Tax|GST)\\s*[:\\-]?\\s*£?\\s*([0-9,]+(?:\\.\\d{2})?)"), text);

        // Total = LAST Total in file
        Double total = null;
        Matcher tm = Pattern.compile("(?i)(?<!Sub)(?<!Grand\\s)Total\\s*[:\\-]?\\s*£?\\s*([0-9,]+(?:\\.\\d{2})?)").matcher(text);
        while (tm.find()) { total = Double.parseDouble(tm.group(1).replace(",", "")); }

        // --- Line Items ---
        List<LineItem> items = new ArrayList<>();
        for (String line : text.split("\\n")) {
            Matcher m = Pattern.compile("(.+?)\\s+(\\d+)\\s+([0-9,]+\\.\\d{2})\\s+([0-9,]+\\.\\d{2})").matcher(line);
            if (m.find() && !line.toLowerCase().contains("total") && !line.toLowerCase().contains("subtotal")) {
                LineItem li = new LineItem();
                li.setDescription(m.group(1).trim());
                li.setQty(Integer.parseInt(m.group(2)));
                li.setUnitPrice(Double.parseDouble(m.group(3).replace(",", "")));
                li.setLineTotal(Double.parseDouble(m.group(4).replace(",", "")));
                items.add(li);
            }
        }

        // --- Validation ---
        String status = "SAFE";
        String duplicateReason = null;
        boolean duplicate = false;

        if (invNo == null || vendor == null || total == null) {
            status = "DON'T_APPROVE";
        }

        // --- FIX FOR TEST 5: Messy / Unparsable Line Items ---
        if (items.isEmpty() && subtotal != null && total != null) {
            status = "NEEDS_REVIEW";
        }

        if (!items.isEmpty() && subtotal != null) {
            double sum = items.stream().mapToDouble(LineItem::getLineTotal).sum();
            if (Math.abs(sum - subtotal) > 0.01) status = "NEEDS_REVIEW";
        }
        if (subtotal != null && tax != null && total != null) {
            if (Math.abs((subtotal + tax) - total) > 0.01) status = "NEEDS_REVIEW";
        }
        if (total != null && total > 10000) status = "NEEDS_REVIEW";

        // --- Duplicate check - FIXED: NORMALIZED COMPARISON ---
        if (vendor != null && invNo != null && total != null) {
            String newVendorClean = normalizeVendor(vendor);
            String newInvClean = normalizeInvoiceNo(invNo);
            List<Invoice> all = invoiceRepo.findAll();
            for (Invoice existing : all) {
                String oldVendorClean = normalizeVendor(existing.getVendor());
                String oldInvClean = normalizeInvoiceNo(existing.getInvoiceNumber());
                if (oldVendorClean.equals(newVendorClean)
                    && oldInvClean.equals(newInvClean)
                    && existing.getTotal() != null
                    && Math.abs(existing.getTotal() - total) < 0.01) {
                    duplicate = true;
                    duplicateReason = "Same vendor + invoice number + total already seen on ID " + existing.getId() + " - Possible double payment!";
                    status = "DUPLICATE";
                    break;
                }
            }
        }

        // NO BUILDER - Use setters (No Lombok)
        Invoice inv = new Invoice();
        inv.setVendor(vendor);
        inv.setInvoiceNumber(invNo);
        inv.setInvoiceDate(invDate);
        inv.setDueDate(dueDate);
        inv.setSubtotal(subtotal);
        inv.setTax(tax);
        inv.setTotal(total);
        inv.setStatus(status);
        inv.setDuplicateRisk(duplicate);
        inv.setDuplicateReason(duplicateReason);
        inv.setFileName(file.getOriginalFilename());

        for (LineItem li : items) li.setInvoice(inv);
        inv.setLineItems(items);

        return invoiceRepo.save(inv);
    }

    public List<Invoice> getAll() { return invoiceRepo.findAll(); }



@Transactional
public Invoice decide(Long id, String action, String decidedBy, String reason) {

    Invoice inv = invoiceRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Invoice not found"));

    // Prevent unsafe approval
    if ("APPROVED".equals(action)
            && !"SAFE".equals(inv.getStatus())) {

        throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.CONFLICT,
                "Only SAFE invoices can be approved."
        );
    }

    if (!"APPROVED".equals(action)
            && !"SENT_FOR_REVIEW".equals(action)) {
        throw new IllegalArgumentException("Invalid action");
    }

    // Update invoice
    inv.setStatus(action);
    invoiceRepo.save(inv);

    // Create audit record
    AuditLog log = new AuditLog();

    log.setInvoiceId(id);
    log.setAction(action);
    log.setDecidedBy(decidedBy);
    log.setReason(reason);

    // Save audit record immediately
    AuditLog savedLog = auditRepo.saveAndFlush(log);

    System.out.println("AUDIT LOG SAVED SUCCESSFULLY!");
    System.out.println("Audit ID: " + savedLog.getId());
    System.out.println("Invoice ID: " + savedLog.getInvoiceId());

    return inv;
}


}