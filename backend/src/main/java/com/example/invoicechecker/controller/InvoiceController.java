package com.example.invoicechecker.controller;

import com.example.invoicechecker.model.Invoice;
import com.example.invoicechecker.service.InvoiceService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;

@RestController
@RequestMapping("/api/invoices")
@CrossOrigin(origins = {"http://127.0.0.1:5500", "http://localhost:5500", "http://localhost:3000", "http://localhost:8080"})
public class InvoiceController {

    private final InvoiceService service;
    public InvoiceController(InvoiceService service) { this.service = service; }

    @PostMapping("/upload")
    public Invoice upload(@RequestParam("file") MultipartFile file) throws Exception {
        return service.process(file);
    }

    @GetMapping
    public List<Invoice> getAll() { return service.getAll(); }

    @PostMapping("/{id}/approve")
    public Invoice approve(@PathVariable Long id, @RequestParam(defaultValue="clerk") String by) {
        return service.decide(id, "APPROVED", by, "Approved by clerk");
    }

    @PostMapping("/{id}/review")
    public Invoice review(@PathVariable Long id, @RequestParam(defaultValue="clerk") String by) {
        return service.decide(id, "SENT_FOR_REVIEW", by, "Needs human look");
    }
}
