import time
import logging
from typing import Optional
from fastapi import APIRouter, UploadFile, File, Form, HTTPException, status
from app.processors import get_processor_for_file
from app.services.chunker import RecursiveCharacterChunker
from app.schemas.document import ProcessDocumentResponse, ExtractionResult, HealthResponse

logger = logging.getLogger("nexus.routes")
router = APIRouter()


@router.get("/health", response_model=HealthResponse)
def health():
    return HealthResponse(
        status="UP",
        service="nexus-ai-document-service",
        version="1.0.0",
        supported_extensions=[".pdf", ".docx", ".txt", ".md", ".markdown", ".csv", ".json"]
    )


@router.post("/api/v1/extract", response_model=ExtractionResult)
async def extract_document(
    file: UploadFile = File(...)
):
    filename = file.filename or "unknown.txt"
    processor = get_processor_for_file(filename)
    if not processor:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Unsupported file format for '{filename}'. Supported extensions are .pdf, .docx, .txt, .md"
        )

    file_bytes = await file.read()
    if not file_bytes:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Uploaded file is empty"
        )

    try:
        return processor.extract(file_bytes, filename)
    except Exception as e:
        logger.error(f"Error extracting document {filename}: {str(e)}")
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail=str(e)
        )


@router.post("/api/v1/process", response_model=ProcessDocumentResponse)
async def process_and_chunk_document(
    file: UploadFile = File(...),
    chunk_size: Optional[int] = Form(800),
    chunk_overlap: Optional[int] = Form(150)
):
    start_time = time.time()
    filename = file.filename or "unknown.txt"
    processor = get_processor_for_file(filename)
    if not processor:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Unsupported file format for '{filename}'. Supported extensions are .pdf, .docx, .txt, .md"
        )

    file_bytes = await file.read()
    if not file_bytes:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Uploaded file is empty"
        )

    try:
        extraction = processor.extract(file_bytes, filename)
        
        c_size = max(100, chunk_size or 800)
        c_overlap = max(0, min(chunk_overlap or 150, c_size - 1))
        
        chunker = RecursiveCharacterChunker(chunk_size=c_size, chunk_overlap=c_overlap)
        chunks = chunker.chunk_pages(extraction.pages)
        
        # If no chunks produced from pages, fallback to plain text chunking
        if not chunks and extraction.full_text:
            chunks = chunker.chunk_plain_text(extraction.full_text)

        elapsed_ms = round((time.time() - start_time) * 1000, 2)

        return ProcessDocumentResponse(
            document_name=filename,
            file_type=extraction.file_type,
            total_pages=extraction.total_pages,
            total_characters=extraction.total_characters,
            total_chunks=len(chunks),
            chunks=chunks,
            processing_time_ms=elapsed_ms,
            status="SUCCESS"
        )
    except Exception as e:
        elapsed_ms = round((time.time() - start_time) * 1000, 2)
        logger.error(f"Failed processing {filename}: {str(e)}")
        return ProcessDocumentResponse(
            document_name=filename,
            file_type="UNKNOWN",
            total_pages=0,
            total_characters=0,
            total_chunks=0,
            chunks=[],
            processing_time_ms=elapsed_ms,
            status="FAILED",
            error_details=str(e)
        )
