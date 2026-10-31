from typing import List, Optional
from app.processors.base import BaseDocumentProcessor
from app.processors.pdf_processor import PdfProcessor
from app.processors.docx_processor import DocxProcessor
from app.processors.text_processor import TextProcessor

PROCESSORS: List[BaseDocumentProcessor] = [
    PdfProcessor(),
    DocxProcessor(),
    TextProcessor()
]

def get_processor_for_file(filename: str) -> Optional[BaseDocumentProcessor]:
    for processor in PROCESSORS:
        if processor.can_process(filename):
            return processor
    return None
