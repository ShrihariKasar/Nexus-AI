package com.nexus.document.service;

import com.nexus.common.exception.BusinessException;
import com.nexus.document.config.DocumentProperties;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.parser.microsoft.ooxml.OOXMLParser;
import org.apache.tika.parser.pdf.PDFParser;
import org.apache.tika.parser.txt.TXTParser;
import org.apache.tika.sax.BodyContentHandler;
import org.apache.tika.sax.ToXMLContentHandler;
import org.springframework.stereotype.Service;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DocumentExtractionService {

    private static final Pattern PAGE_DIV_PATTERN =
            Pattern.compile("<div class=\"page\">(.*?)</div>", Pattern.DOTALL);
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");

    private final DocumentProperties properties;
    private final Tika tika = new Tika();

    public DocumentExtractionService(DocumentProperties properties) {
        this.properties = properties;
    }

    public String detectContentType(InputStream inputStream, String filename) {
        try {
            InputStream markable = inputStream.markSupported()
                    ? inputStream
                    : new BufferedInputStream(inputStream);
            return tika.detect(markable, filename);
        } catch (Exception ex) {
            throw new BusinessException("Unable to inspect uploaded file content type");
        }
    }

    public ExtractedDocument extract(InputStream inputStream, String fileExtension, String filename) {
        String ext = fileExtension != null ? fileExtension.toLowerCase(Locale.ROOT) : "";
        Metadata metadata = new Metadata();
        if (filename != null && !filename.isBlank()) {
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, filename);
        }

        try {
            ParseContext context = new ParseContext();

            if ("pdf".equals(ext)) {
                return extractPdfWithPageAwareness(new PDFParser(), inputStream, metadata, context);
            }

            Parser parser = switch (ext) {
                case "docx" -> new OOXMLParser();
                case "txt" -> new TXTParser();
                default -> new AutoDetectParser();
            };

            BodyContentHandler handler = new BodyContentHandler(properties.maxExtractedChars());
            parser.parse(inputStream, handler, metadata, context);
            String normalized = normalizeText(handler.toString());
            if (normalized.isBlank()) {
                throw new BusinessException("Extracted document text is empty");
            }

            Map<String, String> extractedMeta = collectMetadata(metadata);
            Integer pageCount = parseOptionalInteger(metadata.get("xmpTPg:NPages"));
            return new ExtractedDocument(List.of(new PageSegment(null, normalized)), pageCount, extractedMeta);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Failed to parse or extract text from document: " + ex.getMessage());
        }
    }

    private ExtractedDocument extractPdfWithPageAwareness(
            Parser parser,
            InputStream inputStream,
            Metadata metadata,
            ParseContext context
    ) throws Exception {
        ToXMLContentHandler xmlHandler = new ToXMLContentHandler();
        parser.parse(inputStream, xmlHandler, metadata, context);

        String xhtml = xmlHandler.toString();
        if (xhtml.length() > properties.maxExtractedChars() * 4L) {
            throw new BusinessException("Extracted document exceeds maximum allowed size");
        }

        List<PageSegment> segments = new ArrayList<>();
        Matcher matcher = PAGE_DIV_PATTERN.matcher(xhtml);
        int pageNum = 1;
        int totalChars = 0;

        while (matcher.find()) {
            String rawPageHtml = matcher.group(1)
                    .replaceAll("(?i)</p>|</div>|<br\\s*/?>", "\n");
            String plainPage = normalizeText(HTML_TAG_PATTERN.matcher(rawPageHtml).replaceAll(" "));
            if (!plainPage.isBlank()) {
                totalChars += plainPage.length();
                if (totalChars > properties.maxExtractedChars()) {
                    throw new BusinessException("Extracted document exceeds maximum allowed character limit");
                }
                segments.add(new PageSegment(pageNum, plainPage));
            }
            pageNum++;
        }

        if (segments.isEmpty()) {
            String fallback = normalizeText(HTML_TAG_PATTERN.matcher(xhtml).replaceAll(" "));
            if (fallback.isBlank()) {
                throw new BusinessException("Extracted PDF document text is empty");
            }
            segments.add(new PageSegment(null, fallback));
        }

        Integer totalPages = parseOptionalInteger(metadata.get("xmpTPg:NPages"));
        if (totalPages == null && segments.stream().anyMatch(s -> s.pageNumber() != null)) {
            totalPages = segments.size();
        }

        return new ExtractedDocument(segments, totalPages, collectMetadata(metadata));
    }

    static String normalizeText(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String unified = raw.replace("\r\n", "\n").replace("\r", "\n");
        StringBuilder sb = new StringBuilder(unified.length());
        String[] lines = unified.split("\n", -1);
        int blankRun = 0;
        for (String line : lines) {
            String trimmedLine = line.replaceAll("[ \\t\\u00A0]+", " ").trim();
            if (trimmedLine.isEmpty()) {
                blankRun++;
                if (blankRun == 1 && !sb.isEmpty()) {
                    sb.append("\n\n");
                }
            } else {
                if (blankRun == 0 && !sb.isEmpty()) {
                    sb.append('\n');
                }
                sb.append(trimmedLine);
                blankRun = 0;
            }
        }
        return sb.toString().trim();
    }

    private static Map<String, String> collectMetadata(Metadata metadata) {
        Map<String, String> result = new LinkedHashMap<>();
        putIfPresent(result, "title", metadata.get(TikaCoreProperties.TITLE));
        putIfPresent(result, "author", metadata.get(TikaCoreProperties.CREATOR));
        putIfPresent(result, "contentType", metadata.get(Metadata.CONTENT_TYPE));
        return result;
    }

    private static void putIfPresent(Map<String, String> map, String key, String value) {
        if (value != null && !value.isBlank()) {
            map.put(key, value.trim());
        }
    }

    private static Integer parseOptionalInteger(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public record PageSegment(Integer pageNumber, String text) {
    }

    public record ExtractedDocument(
            List<PageSegment> segments,
            Integer totalPages,
            Map<String, String> metadata
    ) {
    }
}
