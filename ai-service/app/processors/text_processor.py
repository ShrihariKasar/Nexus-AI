import logging
from typing import List
from app.processors.base import BaseDocumentProcessor
from app.schemas.document import ExtractionResult, ExtractedPage
from app.services.cleaner import TextCleaner

logger = logging.getLogger("nexus.text_processor")


class TextProcessor(BaseDocumentProcessor):
    """
    Extracts and standardizes plaintext and markdown files.
    """

    SUPPORTED_EXTENSIONS = ('.txt', '.md', '.markdown', '.csv', '.json')

    def can_process(self, filename: str) -> bool:
        lower = filename.lower()
        return any(lower.endswith(ext) for ext in self.SUPPORTED_EXTENSIONS)

    def extract(self, file_bytes: bytes, filename: str) -> ExtractionResult:
        # Detect encoding
        decoded = ""
        for encoding in ['utf-8', 'utf-8-sig', 'latin-1', 'cp1252']:
            try:
                decoded = file_bytes.decode(encoding)
                break
            except UnicodeDecodeError:
                continue

        if not decoded and file_bytes:
            decoded = file_bytes.decode('utf-8', errors='replace')

        cleaned_text = TextCleaner.clean(decoded)
        
        # Paginate every 2000 characters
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

        file_type = "MARKDOWN" if filename.lower().endswith(('.md', '.markdown')) else "TEXT"

        return ExtractionResult(
            document_name=filename,
            file_type=file_type,
            total_pages=len(pages),
            total_characters=len(cleaned_text),
            pages=pages,
            full_text=cleaned_text
        )
