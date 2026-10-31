import re


class TextCleaner:
    """
    Cleans and normalizes extracted text from documents while preserving
    semantic structure, headers, lists, and table formatting.
    """

    @staticmethod
    def clean(text: str) -> str:
        if not text:
            return ""

        # Remove null bytes and unprintable control characters (except newline, tab, carriage return)
        cleaned = re.sub(r'[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]', '', text)

        # Normalize unicode quotes and dashes
        cleaned = (
            cleaned.replace('\u2018', "'")
            .replace('\u2019', "'")
            .replace('\u201c', '"')
            .replace('\u201d', '"')
            .replace('\u2014', '--')
            .replace('\u2013', '-')
            .replace('\u2026', '...')
            .replace('\u00a0', ' ')
        )

        # Normalize windows and old mac line breaks to \n
        cleaned = cleaned.replace('\r\n', '\n').replace('\r', '\n')

        # Replace 3 or more consecutive newlines with 2 newlines (preserve paragraphs)
        cleaned = re.sub(r'\n{3,}', '\n\n', cleaned)

        # Replace excessive spaces and tabs on a line while preserving single spaces
        cleaned = re.sub(r'[ \t]+', ' ', cleaned)

        # Strip whitespace at line starts and ends
        lines = [line.strip() for line in cleaned.split('\n')]
        cleaned = '\n'.join(lines).strip()

        return cleaned
