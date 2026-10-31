import io
import logging
from typing import List
from app.processors.base import BaseDocumentProcessor
from app.schemas.document import ExtractionResult, ExtractedPage
from app.services.cleaner import TextCleaner

logger = logging.getLogger("nexus.pdf_processor")


class PdfProcessor(BaseDocumentProcessor):
    """
    Extracts text and page metadata from PDF documents.
    Supports PyMuPDF (fitz) and falls back to pypdf if PyMuPDF is unavailable.
    """

    def can_process(self, filename: str) -> bool:
        return filename.lower().endswith('.pdf')

    def extract(self, file_bytes: bytes, filename: str) -> ExtractionResult:
        pages: List[ExtractedPage] = []

        # Attempt extraction using PyMuPDF (fitz) first
        try:
            import fitz
            doc = fitz.open(stream=file_bytes, filetype="pdf")
            for page_index in range(len(doc)):
                page = doc[page_index]
                text = page.get_text()
                clean_text = TextCleaner.clean(text)
                pages.append(
                    ExtractedPage(
                        page_number=page_index + 1,
                        content=clean_text,
                        char_count=len(clean_text),
                        token_estimate=max(1, len(clean_text) // 4)
                    )
                )
            doc.close()
            logger.info(f"Successfully processed PDF '{filename}' with PyMuPDF: {len(pages)} pages.")
        except ImportError:
            # Fallback to pypdf
            logger.info("PyMuPDF not available, falling back to pypdf.")
            try:
                import pypdf
                reader = pypdf.PdfReader(io.BytesIO(file_bytes))
                for page_index, page in enumerate(reader.pages):
                    text = page.extract_text() or ""
                    clean_text = TextCleaner.clean(text)
                    pages.append(
                        ExtractedPage(
                            page_number=page_index + 1,
                            content=clean_text,
                            char_count=len(clean_text),
                            token_estimate=max(1, len(clean_text) // 4)
                        )
                    )
                logger.info(f"Successfully processed PDF '{filename}' with pypdf: {len(pages)} pages.")
            except Exception as e:
                logger.error(f"Failed to process PDF with pypdf: {str(e)}")
                raise ValueError(f"Error parsing PDF document '{filename}': {str(e)}")
        except Exception as e:
            logger.error(f"Failed to process PDF with PyMuPDF: {str(e)}")
            raise ValueError(f"Error parsing PDF document '{filename}': {str(e)}")

        full_text = "\n\n".join(p.content for p in pages if p.content)
        total_chars = sum(p.char_count for p in pages)

        return ExtractionResult(
            document_name=filename,
            file_type="PDF",
            total_pages=len(pages),
            total_characters=total_chars,
            pages=pages,
            full_text=full_text
        )
