import { createRequire } from "node:module";
import path from "node:path";
import mammoth from "mammoth";
import { z } from "zod";
import { generateAiResponse, type AiProviderName } from "./aiRouter.js";

const require = createRequire(import.meta.url);

export interface StructuredExperience {
  company: string;
  role: string;
  duration: string;
  highlights: string[];
}

export interface StructuredEducation {
  degree: string;
  institution: string;
  year: string;
  grade: string;
}

export interface StructuredProject {
  name: string;
  techStack: string[];
  summary: string;
}

export interface ParsedResumeResult {
  rawText: string;
  textLength: number;
  extractionMode: AiProviderName | "deterministic_fallback";
  skills: string[];
  experience: string[];
  education: string[];
  experienceEntries: StructuredExperience[];
  educationEntries: StructuredEducation[];
  projects: StructuredProject[];
}

const KNOWN_SKILLS = [
  "Kotlin", "Java", "Python", "TypeScript", "JavaScript", "Node.js", "Express",
  "React", "Next.js", "Jetpack Compose", "Android", "Swift", "iOS", "Flutter",
  "Dart", "SQL", "PostgreSQL", "MongoDB", "Redis", "GraphQL", "REST API",
  "Docker", "Kubernetes", "AWS", "GCP", "Firebase", "Git", "CI/CD",
  "TensorFlow", "PyTorch", "Machine Learning", "Data Analysis", "Pandas",
  "Power BI", "Tableau", "Excel", "Figma", "UI/UX", "Product Management",
  "Financial Modeling", "Valuation", "C++", "Go", "Rust"
];

const GeminiResumeSchema = z.object({
  skills: z.array(z.string().trim().min(1).max(80)).max(100).default([]),
  experience: z
    .array(
      z.object({
        company: z.string().trim().max(160).default(""),
        role: z.string().trim().max(160).default(""),
        duration: z.string().trim().max(100).default(""),
        highlights: z.array(z.string().trim().max(320)).max(8).default([])
      })
    )
    .max(20)
    .default([]),
  education: z
    .array(
      z.object({
        degree: z.string().trim().max(160).default(""),
        institution: z.string().trim().max(200).default(""),
        year: z.string().trim().max(60).default(""),
        grade: z.string().trim().max(60).default("")
      })
    )
    .max(10)
    .default([]),
  projects: z
    .array(
      z.object({
        name: z.string().trim().max(160).default(""),
        techStack: z.array(z.string().trim().max(60)).max(20).default([]),
        summary: z.string().trim().max(400).default("")
      })
    )
    .max(15)
    .default([])
});

async function extractPdfText(buffer: Buffer): Promise<string> {
  // Import internal implementation directly to avoid pdf-parse's root test-file side-effect
  const pdfParse = require("pdf-parse/lib/pdf-parse.js") as (
    buf: Buffer
  ) => Promise<{ text: string }>;
  const parsed = await pdfParse(buffer);
  return parsed.text ?? "";
}

async function extractDocxText(buffer: Buffer): Promise<string> {
  const result = await mammoth.extractRawText({ buffer });
  return result.value ?? "";
}

function escapeRegExp(str: string): string {
  return str.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

function extractLinesByKeywords(lines: string[], keywords: string[], limit: number): string[] {
  const matches: string[] = [];
  for (const line of lines) {
    const lower = line.toLowerCase();
    if (keywords.some((kw) => lower.includes(kw))) {
      matches.push(line.slice(0, 220));
      if (matches.length >= limit) break;
    }
  }
  return matches;
}

function deduplicateStrings(items: string[]): string[] {
  const seen = new Set<string>();
  const out: string[] = [];
  for (const item of items) {
    const trimmed = item.trim();
    const key = trimmed.toLowerCase();
    if (trimmed && !seen.has(key)) {
      seen.add(key);
      out.push(trimmed);
    }
  }
  return out;
}

function formatExperienceSummary(entry: StructuredExperience): string {
  const header = [entry.role, entry.company ? `@ ${entry.company}` : "", entry.duration ? `(${entry.duration})` : ""]
    .filter(Boolean)
    .join(" ");
  const highlight = entry.highlights[0] ? ` — ${entry.highlights[0]}` : "";
  return `${header}${highlight}`.trim().slice(0, 480);
}

function formatEducationSummary(entry: StructuredEducation): string {
  return [entry.degree, entry.institution, entry.year, entry.grade]
    .filter(Boolean)
    .join(" · ")
    .slice(0, 480);
}

async function tryAiStructuredExtraction(normalizedText: string): Promise<{
  providerUsed: AiProviderName;
  skills: string[];
  experienceEntries: StructuredExperience[];
  educationEntries: StructuredEducation[];
  projects: StructuredProject[];
} | null> {
  if (normalizedText.length < 20) {
    return null;
  }

  const systemInstruction = `You are a precise resume parser. Extract ONLY facts explicitly stated in the resume text.
Return valid JSON matching this schema:
{
  "skills": string[],
  "experience": [{ "company": string, "role": string, "duration": string, "highlights": string[] }],
  "education": [{ "degree": string, "institution": string, "year": string, "grade": string }],
  "projects": [{ "name": string, "techStack": string[], "summary": string }]
}
Rules:
- Extract ALL technical tools, programming languages, frameworks, libraries, databases, cloud platforms, and domain skills into "skills" (not capped to a fixed list).
- Never invent companies, degrees, dates, or CGPA/percentages not in the text.
- If a field like grade/CGPA/duration is absent, use "".`;

  const aiRes = await generateAiResponse({
    task: "structured",
    systemInstruction,
    prompt: `RESUME_TEXT:\n${normalizedText.slice(0, 18_000)}`,
    temperature: 0.1,
    maxTokens: 1500,
    jsonMode: true,
    validateJson: (parsed) => GeminiResumeSchema.safeParse(parsed).success
  });

  if (!aiRes) return null;

  try {
    const parsed = GeminiResumeSchema.safeParse(JSON.parse(aiRes.text));
    if (!parsed.success) return null;

    const data = parsed.data;
    const skills = deduplicateStrings(data.skills);
    const experienceEntries = data.experience.filter((e) => e.company || e.role || e.highlights.length > 0);
    const educationEntries = data.education.filter((e) => e.degree || e.institution);
    const projects = data.projects.filter((p) => p.name || p.summary || p.techStack.length > 0);

    if (
      skills.length === 0 &&
      experienceEntries.length === 0 &&
      educationEntries.length === 0 &&
      projects.length === 0
    ) {
      return null;
    }

    return {
      providerUsed: aiRes.providerUsed,
      skills,
      experienceEntries,
      educationEntries,
      projects
    };
  } catch {
    return null;
  }
}

export async function parseResumeBuffer(
  buffer: Buffer,
  originalName: string,
  mimeType: string
): Promise<ParsedResumeResult> {
  const ext = path.extname(originalName).toLowerCase();
  let rawText = "";

  if (ext === ".pdf" || mimeType === "application/pdf") {
    rawText = await extractPdfText(buffer);
  } else if (
    ext === ".docx" ||
    mimeType === "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
  ) {
    rawText = await extractDocxText(buffer);
  } else {
    // Fallback for legacy .doc or plain-text resumes
    rawText = buffer.toString("utf8").replace(/[^\x20-\x7E\n\r\t]/g, " ");
  }

  const normalized = rawText.replace(/\r\n/g, "\n").replace(/[ \t]+/g, " ").trim();

  // Primary: Multi-provider AI structured JSON extraction (Gemini -> Groq -> OpenRouter)
  const aiResult = await tryAiStructuredExtraction(normalized);
  if (aiResult) {
    return {
      rawText: normalized.slice(0, 25_000),
      textLength: normalized.length,
      extractionMode: aiResult.providerUsed,
      skills: aiResult.skills,
      experienceEntries: aiResult.experienceEntries,
      educationEntries: aiResult.educationEntries,
      projects: aiResult.projects,
      experience: aiResult.experienceEntries.map(formatExperienceSummary).filter(Boolean),
      education: aiResult.educationEntries.map(formatEducationSummary).filter(Boolean)
    };
  }

  // Deterministic fallback when GEMINI_API_KEY is unset or LLM call fails
  const skills = KNOWN_SKILLS.filter((skill) => {
    const pattern = new RegExp(`(^|[^a-z0-9+])${escapeRegExp(skill)}([^a-z0-9+]|$)`, "i");
    return pattern.test(normalized);
  });

  const lines = normalized
    .split("\n")
    .map((l) => l.trim())
    .filter((l) => l.length >= 6);

  const experience = extractLinesByKeywords(
    lines,
    ["intern", "engineer", "developer", "analyst", "manager", "built", "led", "worked"],
    6
  );
  const education = extractLinesByKeywords(
    lines,
    ["b.tech", "btech", "b.e", "bachelor", "master", "mba", "university", "institute", "college"],
    4
  );

  return {
    rawText: normalized.slice(0, 25_000),
    textLength: normalized.length,
    extractionMode: "deterministic_fallback",
    skills,
    experience,
    education,
    experienceEntries: [],
    educationEntries: [],
    projects: []
  };
}
