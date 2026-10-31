import io
try:
    import pytest
except ImportError:
    pytest = None
from app.services.cleaner import TextCleaner
from app.services.chunker import RecursiveCharacterChunker
from app.processors.text_processor import TextProcessor
from app.schemas.document import ExtractedPage


def test_text_cleaner():
    raw = "Hello   world!\r\n\r\n\r\n\r\nNew   paragraph.\u201cQuoted\u201d\x00"
    cleaned = TextCleaner.clean(raw)
    assert "Hello world!" in cleaned
    assert "New paragraph." in cleaned
    assert '"Quoted"' in cleaned
    assert "\x00" not in cleaned
    assert "\n\n\n" not in cleaned


def test_recursive_chunker():
    text = (
        "Nexus is an enterprise AI knowledge platform. It connects disparate documents "
        "and extracts actionable intelligence using advanced RAG pipelines.\n\n"
        "Key capabilities include semantic vector search, strict tenant isolation, "
        "and context-aware LLM synthesis with source citations.\n\n"
        "Security is central to Nexus, enforcing role-based access control and encrypted storage."
    )
    chunker = RecursiveCharacterChunker(chunk_size=120, chunk_overlap=30)
    chunks = chunker.chunk_plain_text(text)
    
    assert len(chunks) > 1
    for chunk in chunks:
        assert len(chunk.content) <= 150
        assert chunk.metadata.char_count == len(chunk.content)
        assert chunk.metadata.token_count_estimate > 0


def test_text_processor():
    processor = TextProcessor()
    sample_content = b"# Document Header\n\nThis is a sample document for testing the text extractor."
    result = processor.extract(sample_content, "sample.md")
    
    assert result.document_name == "sample.md"
    assert result.file_type == "MARKDOWN"
    assert result.total_characters > 0
    assert len(result.pages) >= 1
    assert "Document Header" in result.full_text


def test_chunker_page_mapping():
    pages = [
        ExtractedPage(page_number=1, content="Page 1 content about Nexus AI architecture.", char_count=42, token_estimate=10),
        ExtractedPage(page_number=2, content="Page 2 content discussing pgvector similarity algorithms.", char_count=57, token_estimate=14)
    ]
    chunker = RecursiveCharacterChunker(chunk_size=100, chunk_overlap=20)
    chunks = chunker.chunk_pages(pages)
    
    assert len(chunks) >= 2
    assert chunks[0].metadata.page_number == 1
    assert any(c.metadata.page_number == 2 for c in chunks)
