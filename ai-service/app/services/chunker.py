import re
from typing import List, Optional
from app.schemas.document import DocumentChunk, ChunkMetadata, ExtractedPage
from app.services.cleaner import TextCleaner


class RecursiveCharacterChunker:
    """
    Splits text recursively into chunks of specified size with overlap,
    prioritizing natural semantic boundaries (paragraphs, sentences, words).
    Preserves page numbers and header context.
    """

    DEFAULT_SEPARATORS = ["\n\n", "\n", ". ", "? ", "! ", "; ", ", ", " ", ""]

    def __init__(self, chunk_size: int = 800, chunk_overlap: int = 150, separators: Optional[List[str]] = None):
        if chunk_overlap >= chunk_size:
            raise ValueError(f"chunk_overlap ({chunk_overlap}) must be strictly less than chunk_size ({chunk_size})")
        self.chunk_size = chunk_size
        self.chunk_overlap = chunk_overlap
        self.separators = separators or self.DEFAULT_SEPARATORS

    def _split_text(self, text: str, separators: List[str]) -> List[str]:
        final_chunks: List[str] = []
        separator = separators[-1]
        new_separators: List[str] = []

        for i, sep in enumerate(separators):
            if sep == "":
                separator = ""
                break
            if sep in text:
                separator = sep
                new_separators = separators[i + 1:]
                break

        splits = text.split(separator) if separator != "" else list(text)

        good_splits: List[str] = []
        for s in splits:
            if not s.strip():
                continue
            if len(s) < self.chunk_size:
                good_splits.append(s)
            else:
                if new_separators:
                    sub_splits = self._split_text(s, new_separators)
                    good_splits.extend(sub_splits)
                else:
                    # Fallback to hard slice if no more separators
                    for j in range(0, len(s), self.chunk_size - self.chunk_overlap):
                        good_splits.append(s[j:j + self.chunk_size])

        # Merge splits up to chunk_size respecting chunk_overlap
        current_chunk: List[str] = []
        current_length = 0

        for piece in good_splits:
            piece_len = len(piece) + (len(separator) if current_chunk else 0)
            if current_length + piece_len > self.chunk_size and current_chunk:
                joined = separator.join(current_chunk).strip()
                if joined:
                    final_chunks.append(joined)
                
                # Keep overlap pieces from current_chunk
                overlap_pieces: List[str] = []
                overlap_len = 0
                for rev_piece in reversed(current_chunk):
                    if overlap_len + len(rev_piece) <= self.chunk_overlap:
                        overlap_pieces.insert(0, rev_piece)
                        overlap_len += len(rev_piece) + len(separator)
                    else:
                        break
                current_chunk = overlap_pieces
                current_length = overlap_len

            current_chunk.append(piece)
            current_length += piece_len

        if current_chunk:
            joined = separator.join(current_chunk).strip()
            if joined:
                final_chunks.append(joined)

        return final_chunks

    def _extract_section_title(self, text: str) -> Optional[str]:
        lines = text.strip().split('\n')
        for line in lines[:3]:
            stripped = line.strip()
            # Markdown heading
            if stripped.startswith('#'):
                return stripped.lstrip('#').strip()
            # Short uppercase or title line
            if 3 < len(stripped) < 70 and (stripped.isupper() or stripped.istitle()):
                return stripped
        return None

    def chunk_pages(self, pages: List[ExtractedPage]) -> List[DocumentChunk]:
        """
        Chunks text while mapping each chunk accurately to its source page.
        """
        chunks: List[DocumentChunk] = []
        chunk_idx = 0

        for page in pages:
            cleaned_page_text = TextCleaner.clean(page.content)
            if not cleaned_page_text:
                continue

            raw_chunks = self._split_text(cleaned_page_text, self.separators)
            for raw in raw_chunks:
                clean_chunk = raw.strip()
                if not clean_chunk:
                    continue

                section = self._extract_section_title(clean_chunk)
                char_count = len(clean_chunk)
                token_estimate = max(1, char_count // 4)

                chunks.append(
                    DocumentChunk(
                        chunk_index=chunk_idx,
                        content=clean_chunk,
                        metadata=ChunkMetadata(
                            chunk_index=chunk_idx,
                            page_number=page.page_number,
                            token_count_estimate=token_estimate,
                            char_count=char_count,
                            section_title=section
                        )
                    )
                )
                chunk_idx += 1

        return chunks

    def chunk_plain_text(self, text: str) -> List[DocumentChunk]:
        """
        Fallback chunker when page structure is not available (e.g. TXT or Markdown).
        """
        cleaned = TextCleaner.clean(text)
        if not cleaned:
            return []

        raw_chunks = self._split_text(cleaned, self.separators)
        chunks: List[DocumentChunk] = []

        for idx, raw in enumerate(raw_chunks):
            clean_chunk = raw.strip()
            if not clean_chunk:
                continue

            section = self._extract_section_title(clean_chunk)
            char_count = len(clean_chunk)
            token_estimate = max(1, char_count // 4)

            chunks.append(
                DocumentChunk(
                    chunk_index=idx,
                    content=clean_chunk,
                    metadata=ChunkMetadata(
                        chunk_index=idx,
                        page_number=1,
                        token_count_estimate=token_estimate,
                        char_count=char_count,
                        section_title=section
                    )
                )
            )

        return chunks
