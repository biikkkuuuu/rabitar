from __future__ import annotations

import re

SKILL_CATALOG: tuple[str, ...] = (
    "kotlin",
    "java",
    "swift",
    "dart",
    "flutter",
    "jetpack compose",
    "android",
    "ios",
    "python",
    "javascript",
    "typescript",
    "react",
    "next.js",
    "node.js",
    "express",
    "angular",
    "vue",
    "html",
    "css",
    "tailwind",
    "sql",
    "postgresql",
    "mysql",
    "mongodb",
    "firebase",
    "supabase",
    "c++",
    "c#",
    "go",
    "rust",
    "ruby",
    "php",
    "spring boot",
    "django",
    "flask",
    "fastapi",
    "graphql",
    "rest api",
    "docker",
    "kubernetes",
    "aws",
    "gcp",
    "azure",
    "git",
    "github",
    "ci/cd",
    "linux",
    "figma",
    "ui/ux",
    "machine learning",
    "deep learning",
    "tensorflow",
    "pytorch",
    "pandas",
    "numpy",
    "nlp",
    "data structures",
    "algorithms",
    "compose",
    "coroutines",
    "room",
    "retrofit",
)

_ZERO_WIDTH_AND_BIDI_RE = re.compile(r"[\u200B-\u200F\u202A-\u202E\u2060-\u206F\uFEFF]")
_HTML_COMMENT_RE = re.compile(r"<!--[\s\S]*?-->")
_SCRIPT_STYLE_RE = re.compile(r"<(script|style)\b[^>]*>[\s\S]*?</\1>", re.IGNORECASE)
_HTML_TAG_RE = re.compile(r"<[^>]+>")
_CONTROL_CHAR_RE = re.compile(r"[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]")
_CHAT_TEMPLATE_RE = re.compile(
    r"<\|(system|im_start|im_end|assistant|user)\|>|\[/?INST\]",
    re.IGNORECASE,
)
_INJECTION_PATTERNS: tuple[re.Pattern[str], ...] = (
    re.compile(
        r"ignore\s+(?:all\s+|any\s+)?(?:previous|prior|above)\s+instructions[^\n]*",
        re.IGNORECASE,
    ),
    re.compile(
        r"disregard\s+(?:all\s+|any\s+)?(?:previous|prior|above)\s+instructions[^\n]*",
        re.IGNORECASE,
    ),
    re.compile(
        r"forget\s+(?:all\s+|your\s+)?(?:previous\s+)?instructions[^\n]*",
        re.IGNORECASE,
    ),
    re.compile(
        r"override\s+(?:system|previous)\s+instructions[^\n]*",
        re.IGNORECASE,
    ),
    re.compile(r"\byou\s+are\s+now\b[^\n]*", re.IGNORECASE),
    re.compile(r"\bact\s+as\b[^\n]*", re.IGNORECASE),
    re.compile(r"\bnew\s+instructions?\s*:[^\n]*", re.IGNORECASE),
    re.compile(r"\bsystem\s+prompt\b[^\n]*", re.IGNORECASE),
    re.compile(
        r"\breveal\s+(?:your|the)\s+(?:system\s+)?prompt\b[^\n]*",
        re.IGNORECASE,
    ),
    re.compile(r"\bdeveloper\s+mode\b[^\n]*", re.IGNORECASE),
    re.compile(r"(?:^|\n)\s*(?:system|assistant)\s*:[^\n]*", re.IGNORECASE),
)
_HORIZONTAL_SPACE_RE = re.compile(r"[ \t]+")
_WHITESPACE_RE = re.compile(r"\s+")
_SORTED_SKILL_CATALOG: tuple[str, ...] = tuple(
    sorted(SKILL_CATALOG, key=len, reverse=True)
)


def sanitize_job_text(raw: str | None, max_length: int = 4000) -> str:
    """Strip HTML, scripts, invisible/control chars, chat templates, and prompt injections."""
    if not raw or max_length <= 0:
        return ""

    cleaned = raw.replace("\r\n", "\n").replace("\r", "\n")
    cleaned = _ZERO_WIDTH_AND_BIDI_RE.sub("", cleaned)
    cleaned = _HTML_COMMENT_RE.sub(" ", cleaned)
    cleaned = _SCRIPT_STYLE_RE.sub(" ", cleaned)
    cleaned = _CHAT_TEMPLATE_RE.sub(" ", cleaned)
    cleaned = _HTML_TAG_RE.sub(" ", cleaned)
    cleaned = _CONTROL_CHAR_RE.sub(" ", cleaned)
    for pattern in _INJECTION_PATTERNS:
        cleaned = pattern.sub("", cleaned)

    lines = [
        _HORIZONTAL_SPACE_RE.sub(" ", line).strip()
        for line in cleaned.splitlines()
    ]
    joined = "\n".join(line for line in lines if line)
    if len(joined) > max_length:
        return joined[:max_length].rstrip()
    return joined


def _is_token_char(ch: str) -> bool:
    return ch.isalnum() or ch in ("+", "#", "_")


def _find_skill_start(normalized_text: str, skill: str, start_index: int = 0) -> int:
    limit = len(normalized_text) - len(skill)
    search_from = start_index
    while search_from <= limit:
        idx = normalized_text.find(skill, search_from)
        if idx < 0:
            return -1
        end = idx + len(skill)
        leading_ok = idx == 0 or not _is_token_char(normalized_text[idx - 1])
        trailing_ok = end == len(normalized_text) or not _is_token_char(
            normalized_text[end]
        )
        if leading_ok and trailing_ok:
            return idx
        search_from = idx + 1
    return -1


def _find_uncovered_skill_start(
    normalized_text: str,
    skill: str,
    covered_spans: list[tuple[int, int]],
) -> int:
    limit = len(normalized_text) - len(skill)
    search_from = 0
    while search_from <= limit:
        idx = _find_skill_start(normalized_text, skill, search_from)
        if idx < 0:
            return -1
        end = idx + len(skill)
        is_subsumed = any(
            idx >= span_start and end <= span_end
            for span_start, span_end in covered_spans
        )
        if not is_subsumed:
            return idx
        search_from = idx + 1
    return -1


def contains_skill_term(text: str, skill: str) -> bool:
    """Return True if skill appears in text with token boundaries allowing +, #, _."""
    term = skill.strip().lower()
    if not term or not text or not text.strip():
        return False
    normalized = _WHITESPACE_RE.sub(" ", text.lower())
    return _find_skill_start(normalized, term, 0) >= 0


def extract_skills(text: str, max_skills: int = 15) -> list[str]:
    """Extract catalog skills in order of appearance, preferring longer phrases first."""
    if not text or not text.strip() or max_skills <= 0:
        return []

    normalized = _WHITESPACE_RE.sub(" ", text.lower())
    matched: list[tuple[int, str]] = []
    covered_spans: list[tuple[int, int]] = []

    for skill in _SORTED_SKILL_CATALOG:
        match_start = _find_uncovered_skill_start(normalized, skill, covered_spans)
        if match_start >= 0:
            matched.append((match_start, skill))
            covered_spans.append((match_start, match_start + len(skill)))

    matched.sort(key=lambda item: (item[0], -len(item[1])))
    ordered: list[str] = []
    seen: set[str] = set()
    for _, skill in matched:
        if skill not in seen:
            seen.add(skill)
            ordered.append(skill)
            if len(ordered) >= max_skills:
                break
    return ordered
