package com.jobmatch.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * PDF ingestion helper (wired fully in Step 3).
 *
 * Interview note:
 * - Brute force: re-parse PDF on every match → expensive I/O
 * - Optimized: extract text once at upload, then match on skill sets
 * - Tradeoff: text-layer PDFs work; scanned/image PDFs need OCR (out of scope for v1)
 */
@Component
public class PdfTextExtractor {

    private final int maxPages;

    public PdfTextExtractor(@Value("${app.pdf.max-pages:20}") int maxPages) {
        this.maxPages = maxPages;
    }

    public String extractText(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("PDF file is empty");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only .pdf files are supported");
        }

        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            if (document.getNumberOfPages() > maxPages) {
                throw new IllegalArgumentException(
                        "PDF exceeds max allowed pages (" + maxPages + ")");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException(
                        "No extractable text found. Scanned/image PDFs are not supported without OCR.");
            }
            return text.trim();
        }
    }
}
