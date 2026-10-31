import io
import logging
from typing import List
from app.processors.base import BaseDocumentProcessor
from app.schemas.document import ExtractionResult, ExtractedPage
from app.services.cleaner import TextCleaner

logger = logging.getLogger("nexus.docx_processor")


class DocxProcessor(BaseDocumentProcessor):
    """
    Extracts structured text from Microsoft Word (.docx) files including
    paragraphs, headings, and table cells.
    """

    def can_process(self, filename: str) -> bool:
        return filename.lower().endswith('.docx')

    def extract(self, file_bytes: bytes, filename: str) -> ExtractionResult:
        try:
            import docx
            doc = docx.Document(io.BytesIO(file_bytes))
            
            extracted_elements: List[str] = []

            for paragraph in doc.paragraphs:
                text = paragraph.text.strip()
                if text:
                    extracted_elements.append(text)

            for table in doc.tables:
                for row in table.rows:
                    row_cells = [c.text.strip() for c in row.cells if c.text.strip()]
                    if row_cells:
                        extracted_elements.append(" | ".join(row_cells))

            raw_text = "\n\n".join(extracted_elements)
            cleaned_text = TextCleaner.clean(raw_text)

            # Estimate page boundaries (approx 2000 characters per page if no explicit breaks)
            page_size = 2000
            pages: List[ExtractedPage] = []
            
            if not cleaned_text:
                pages.append(ExtractedPage(page_number=1, content="", char_count=0, token_estimate=0))
            else:
                for i in range(0, len(cleaned_text), page_size):
                    chunk = cleaned_text[i:i + page_size]
                    page_num = (i // page_size) + 1
                    pages.append(
                        ExtractedPage(
                            page_number=page_num,
                            content=chunk,
                            char_count=len(chunk),
                            token_estimate=max(1, len(chunk) // 4)
                        )
                    )

            return ExtractionResult(
                document_name=filename,
                file_type="DOCX",
                total_pages=len(pages),
                total_characters=len(cleaned_text),
                pages=pages,
                full_text=cleaned_text
            )

        except Exception as e:
            logger.error(f"Failed to process DOCX file '{filename}': {str(e)}")
            raise ValueError(f"Error parsing Word document '{filename}': {str(e)}")
