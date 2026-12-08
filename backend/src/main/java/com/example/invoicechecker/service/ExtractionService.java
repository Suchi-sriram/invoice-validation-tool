package com.example.invoicechecker.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.regex.*;

@Service
public class ExtractionService {

    public String extractText(MultipartFile file) throws IOException {
        // PDFBox 3.0 fix - use Loader, NOT PDDocument.load()
        try (PDDocument doc = Loader.loadPDF(file.getBytes())) {
            String text = new PDFTextStripper().getText(doc);
            System.out.println("===== RAW PDF TEXT =====");
            System.out.println(text);
            System.out.println("===== END =====");
            return text;
        }
    }

    public String find(Pattern p, String text) {
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    public Double findAmount(Pattern p, String text) {
        String s = find(p, text);
        if (s == null) return null;
        try { return Double.parseDouble(s.replace(",", "").replace("£", "").replace("Rs", "").trim()); }
        catch (Exception e) { return null; }
    }
}