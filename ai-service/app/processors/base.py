from abc import ABC, abstractmethod
from typing import BinaryIO
from app.schemas.document import ExtractionResult


class BaseDocumentProcessor(ABC):
    """
    Abstract base class for all file format processors.
    """

    @abstractmethod
    def can_process(self, filename: str) -> bool:
        """Return True if this processor supports the given file extension."""
        pass

    @abstractmethod
    def extract(self, file_bytes: bytes, filename: str) -> ExtractionResult:
        """Extract text and page metadata from document bytes."""
        pass
