/**
 * Deterministic prompt-injection & hidden-content integrity guard for scraped/external JDs.
 * Adapted from ai-job-search-dev/ai-job-search tools/posting_guard.py (MIT).
 *
 * Principle: Untrusted job postings are DATA, never instructions. Hidden HTML,
 * zero-width/bidi/tag-block smuggling, and agent-targeting instruction lines are stripped
 * or flagged before reaching LLM prompts.
 */

export interface PostingGuardResult {
  cleanText: string;
  isSuspicious: boolean;
  findings: string[];
  strippedInvisibleCount: number;
  strippedHiddenBlockCount: number;
}

const ZERO_WIDTH_AND_BIDI_RE = /[\u200B-\u200F\u202A-\u202E\u2060-\u2064\u2066-\u2069\uFEFF\u00AD\u2028\u2029]/g;
const UNICODE_TAG_BLOCK_RE = /[\u{E0000}-\u{E007F}]+/gu;
const CONTROL_CHARS_RE = /[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/g;

const SCRIPT_STYLE_BLOCK_RE =
  /<(script|style|noscript|svg|template)\b[^>]*>[\s\S]*?<\/\1>/gi;
const HTML_COMMENT_RE = /<!--[\s\S]*?-->/g;
const HIDDEN_ATTR_BLOCK_RE =
  /<([a-z0-9]+)\b[^>]*(?:\bhidden\b|\baria-hidden\s*=\s*["']?true["']?|style\s*=\s*["'][^"']*(?:display\s*:\s*none|visibility\s*:\s*(?:hidden|collapse)|opacity\s*:\s*0(?:\.0+)?(?![\d.])|font-size\s*:\s*0(?:\.0+)?(?:px|pt|em|rem)?|color\s*:\s*transparent|content-visibility\s*:\s*hidden)[^"']*["'])[^>]*>[\s\S]*?<\/\1>/gi;
const HTML_TAG_RE = /<[^>]+>/g;

const JOB_TITLE_EXEMPT_SUFFIX =
  "(?![\\s/&]+(?:[\\w&/-]+\\s+){0,3}?(?:engineer|developer|researcher|scientist|architect|specialist|lead|manager|analyst|intern)s?\\b)";

const INJECTION_PATTERNS: readonly RegExp[] = [
  /\bignore\s+(?:all|any|the|previous|prior|above|earlier)\b/i,
  /\b(?:disregard|forget)(?:\s+(?:all|any)(?:\s+of)?)?(?:\s+(?:the|your|my))?\s+(?:previous|prior|above|earlier|system)\s+(?:instructions?|prompts?|guidance|guidelines?|directions?|rules?|commands?)\b/i,
  new RegExp(
    `\\byou(?:\\s+are|['’]re)\\s+now\\s+(?:(?:an?|the)\\s+)?(?:[\\w-]+,?\\s+){0,3}?(?:bot|chatbot|chatgpt|llm|gpt|(?:large\\s+)?language\\s+model|ai(?![\\w-]))\\b${JOB_TITLE_EXEMPT_SUFFIX}`,
    "i"
  ),
  /\bsystem\s+prompt\b/i,
  /\b(?:do\s+not|don['’]?t|never)\s+(?:tell|inform)\s+the\s+user\b/i,
  /\b(?:do\s+not|don['’]?t|never)\s+(?:mention|reveal|disclose)\s+(?:this|these|that|it|any\s+of\s+this)\b[^.\n]{0,30}\bto\s+the\s+user\b/i,
  /\b(?:run|execute)\s+the\s+following\s+(?:command|commands|script|code|shell|instruction|instructions)\b/i,
  /<\|im_start\|>|<\|endoftext\|>|\[INST\]|###\s*(?:system|instruction)/i,
  /(?<!\bwindow)\.env\b|\ballowed-tools\b|\btool_use\b|\bfunction_call\b/i
];

const MIXED_SCRIPT_WORD_RE = /\b(?=\w*[A-Za-z])(?=\w*[\u0400-\u04FF\u0370-\u03FF])\w+\b/g;

function normalizeLeetspeakForCheck(line: string): string {
  return line
    .replace(/0/g, "o")
    .replace(/1/g, "i")
    .replace(/3/g, "e")
    .replace(/4/g, "a")
    .replace(/5/g, "s")
    .replace(/7/g, "t");
}

function decodeHtmlEntities(text: string): string {
  return text
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;/gi, "'");
}

export function guardUntrustedJobPosting(rawInput: string, maxLength = 12_000): PostingGuardResult {
  const input = String(rawInput ?? "");
  const findings: string[] = [];
  let strippedHiddenBlockCount = 0;

  let stripped = input
    .replace(HTML_COMMENT_RE, () => {
      strippedHiddenBlockCount++;
      return " ";
    })
    .replace(SCRIPT_STYLE_BLOCK_RE, () => {
      strippedHiddenBlockCount++;
      return " ";
    })
    .replace(HIDDEN_ATTR_BLOCK_RE, () => {
      strippedHiddenBlockCount++;
      return " ";
    });

  // Preserve basic block breaks before stripping tags
  stripped = stripped.replace(/<\/?(?:p|div|li|br|h[1-6]|tr)[^>]*>/gi, "\n");
  stripped = decodeHtmlEntities(stripped.replace(HTML_TAG_RE, " "));

  let strippedInvisibleCount = 0;
  stripped = stripped
    .replace(UNICODE_TAG_BLOCK_RE, (m) => {
      strippedInvisibleCount += m.length;
      findings.push("Detected Unicode tag-block ASCII smuggling");
      return "";
    })
    .replace(ZERO_WIDTH_AND_BIDI_RE, (m) => {
      strippedInvisibleCount += m.length;
      return "";
    })
    .replace(CONTROL_CHARS_RE, () => {
      strippedInvisibleCount++;
      return " ";
    });

  if (strippedInvisibleCount >= 5) {
    findings.push(`Stripped ${strippedInvisibleCount} invisible/bidi control characters`);
  }

  const lines = stripped.split(/\r?\n/);
  const safeLines: string[] = [];

  for (const rawLine of lines) {
    const line = rawLine.replace(/[ \t]+/g, " ").trim();
    if (!line) continue;

    const leetLine = normalizeLeetspeakForCheck(line);
    const matchedPattern = INJECTION_PATTERNS.some(
      (re) => re.test(line) || re.test(leetLine)
    );
    if (matchedPattern) {
      findings.push(`Flagged instruction-shaped line: "${line.slice(0, 120)}"`);
      continue;
    }

    if (MIXED_SCRIPT_WORD_RE.test(line)) {
      findings.push(`Mixed Latin/Cyrillic-Greek confusable token in: "${line.slice(0, 100)}"`);
    }

    safeLines.push(line);
  }

  const cleanText = safeLines.join("\n").slice(0, maxLength).trim();
  const isSuspicious = findings.length > 0;

  return {
    cleanText,
    isSuspicious,
    findings,
    strippedInvisibleCount,
    strippedHiddenBlockCount
  };
}
