package com.nexus.document.service;

import com.nexus.common.exception.BusinessException;
import com.nexus.document.config.DocumentProperties;
import com.nexus.document.service.DocumentExtractionService.ExtractedDocument;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentExtractionServiceTest {

    private DocumentExtractionService extractionService;

    @BeforeEach
    void setUp() {
        DocumentProperties props = new DocumentProperties(
                52_428_800L, List.of("pdf", "docx", "txt"), 5_000_000, 1000, 200, 5000, null
        );
        extractionService = new DocumentExtractionService(props);
    }

    @Test
    void shouldExtractPlainTextPreservingParagraphs() {
        String content = "First paragraph.\r\n\r\nSecond   paragraph\twith spaces.";
        ExtractedDocument extracted = extractionService.extract(
                new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)), "txt", "notes.txt"
        );

        assertThat(extracted.segments()).hasSize(1);
        assertThat(extracted.segments().get(0).pageNumber()).isNull();
        assertThat(extracted.segments().get(0).text())
                .isEqualTo("First paragraph.\n\nSecond paragraph with spaces.");
        assertThat(extractionService.detectContentType(
                new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)), "notes.txt"
        )).isEqualTo("text/plain");
    }

    @Test
    void shouldExtractDocxParagraphsUsingTika() throws Exception {
        byte[] docxBytes;
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph p1 = doc.createParagraph();
            p1.createRun().setText("Nexus Enterprise Architecture Overview.");
            XWPFParagraph p2 = doc.createParagraph();
            p2.createRun().setText("Document ingestion uses Apache Tika.");
            doc.write(out);
            docxBytes = out.toByteArray();
        }

        ExtractedDocument extracted = extractionService.extract(
                new ByteArrayInputStream(docxBytes), "docx", "architecture.docx"
        );

        assertThat(extracted.segments()).isNotEmpty();
        assertThat(extracted.segments().get(0).text())
                .contains("Nexus Enterprise Architecture Overview.")
                .contains("Document ingestion uses Apache Tika.");
    }

    @Test
    void shouldExtractPdfWithPageNumbersUsingTika() throws Exception {
        byte[] pdfBytes;
        try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page1 = new PDPage();
            pdf.addPage(page1);
            try (PDPageContentStream cs = new PDPageContentStream(pdf, page1)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Page one content for Nexus RAG.");
                cs.endText();
            }

            PDPage page2 = new PDPage();
            pdf.addPage(page2);
            try (PDPageContentStream cs = new PDPageContentStream(pdf, page2)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Page two content for verification.");
                cs.endText();
            }

            pdf.save(out);
            pdfBytes = out.toByteArray();
        }

        ExtractedDocument extracted = extractionService.extract(
                new ByteArrayInputStream(pdfBytes), "pdf", "guide.pdf"
        );

        assertThat(extracted.totalPages()).isEqualTo(2);
        assertThat(extracted.segments()).hasSize(2);
        assertThat(extracted.segments().get(0).pageNumber()).isEqualTo(1);
        assertThat(extracted.segments().get(0).text()).contains("Page one content");
        assertThat(extracted.segments().get(1).pageNumber()).isEqualTo(2);
        assertThat(extracted.segments().get(1).text()).contains("Page two content");
    }

    @Test
    void shouldRejectEmptyAndCorruptDocuments() {
        assertThatThrownBy(() -> extractionService.extract(
                new ByteArrayInputStream("   \n\n  ".getBytes(StandardCharsets.UTF_8)), "txt", "empty.txt"
        )).isInstanceOf(BusinessException.class);

        assertThatThrownBy(() -> extractionService.extract(
                new ByteArrayInputStream("not-a-valid-pdf-binary".getBytes(StandardCharsets.UTF_8)), "pdf", "bad.pdf"
        )).isInstanceOf(BusinessException.class);
    }
}
