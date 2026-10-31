from typing import List, Optional, Dict, Any
from pydantic import BaseModel, Field


class ChunkMetadata(BaseModel):
    chunk_index: int = Field(..., description="0-based index of the chunk")
    page_number: Optional[int] = Field(None, description="Page number where the chunk originates")
    token_count_estimate: int = Field(..., description="Estimated token count (roughly chars/4)")
    char_count: int = Field(..., description="Exact character count of chunk")
    section_title: Optional[str] = Field(None, description="Extracted header or section title if identified")


class DocumentChunk(BaseModel):
    chunk_index: int
    content: str
    metadata: ChunkMetadata


class ExtractedPage(BaseModel):
    page_number: int
    content: str
    char_count: int
    token_estimate: int


class ExtractionResult(BaseModel):
    document_name: str
    file_type: str
    total_pages: int
    total_characters: int
    pages: List[ExtractedPage]
    full_text: str


class ProcessDocumentResponse(BaseModel):
    document_name: str
    file_type: str
    total_pages: int
    total_characters: int
    total_chunks: int
    chunks: List[DocumentChunk]
    processing_time_ms: float
    status: str = "SUCCESS"
    error_details: Optional[str] = None


class HealthResponse(BaseModel):
    status: str
    service: str
    version: str
    supported_extensions: List[str]
