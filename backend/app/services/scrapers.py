from __future__ import annotations

import asyncio
from dataclasses import dataclass, field
from datetime import datetime, timezone
import hashlib
import html
import re
from typing import Any
from urllib.parse import urlsplit

import httpx
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.sanitizer import extract_skills, sanitize_job_text
from app.db.models import JobModel

__all__ = [
    "sanitize_job_text",
    "NormalizedJob",
    "make_external_id",
    "compute_dedupe_key",
    "infer_region_and_country",
    "infer_global_perk",
    "infer_type_and_level",
    "format_salary",
    "build_match_reason",
    "normalize_raw_job",
    "fetch_remotive",
    "fetch_arbeitnow",
    "fetch_remoteok",
    "fetch_greenhouse_board",
    "fetch_lever_site",
    "deduplicate_jobs",
    "upsert_jobs",
    "sync_all_jobs",
    "seed_jobs_if_empty",
    "SEED_JOBS",
]

USER_AGENT = "RabitarJobBot/0.1 (+https://rabitar.app)"
_DEFAULT_HEADERS: dict[str, str] = {
    "User-Agent": USER_AGENT,
    "Accept": "application/json",
}

_REMOTIVE_URL = "https://remotive.com/api/remote-jobs"
_ARBEITNOW_URL = "https://www.arbeitnow.com/api/job-board-api"
_REMOTEOK_URL = "https://remoteok.com/api"
_GREENHOUSE_API_BASE = "https://boards-api.greenhouse.io/v1/boards"
_LEVER_API_BASE = "https://api.lever.co/v0/postings"

_WHITESPACE_RE = re.compile(r"\s+")
_BOARD_SLUG_RE = re.compile(r"^[a-zA-Z0-9_-]+$")

_INDIA_RE = re.compile(
    r"\b(?:india|remote,\s*india|india\s+remote|bengaluru|bangalore|hyderabad|pune|"
    r"mumbai|new\s+delhi|delhi|noida|gurgaon|gurugram|bhopal|chennai|kolkata|"
    r"ahmedabad|jaipur|kochi|indore|chandigarh)\b",
    re.IGNORECASE,
)
_UK_RE = re.compile(
    r"\b(?:uk|u\.k\.|united\s+kingdom|london|manchester|edinburgh|bristol|"
    r"cambridge|oxford|glasgow|belfast|england|scotland)\b",
    re.IGNORECASE,
)
_EU_RE = re.compile(
    r"\b(?:germany|berlin|munich|hamburg|frankfurt|netherlands|amsterdam|rotterdam|"
    r"france|paris|ireland|dublin|sweden|stockholm|spain|madrid|barcelona|poland|"
    r"warsaw|krakow|portugal|lisbon|italy|milan|austria|vienna|switzerland|zurich|"
    r"denmark|copenhagen|finland|helsinki|belgium|brussels|czech|prague|estonia|"
    r"tallinn|europe|european\s+union|eu|emea)\b",
    re.IGNORECASE,
)
_US_LOC_RE = re.compile(
    r"\b(?:usa|u\.s\.a\.|u\.s\.|us|us\s+only|united\s+states|san\s+francisco|"
    r"new\s+york|nyc|seattle|austin|boston|chicago|los\s+angeles|denver|atlanta|"
    r"california|texas|americas|north\s+america|canada|toronto|vancouver)\b",
    re.IGNORECASE,
)
_US_DESC_RE = re.compile(
    r"\b(?:usa|u\.s\.a\.|u\.s\.|us\s+only|united\s+states|san\s+francisco|"
    r"new\s+york|nyc|seattle|austin|boston|chicago|los\s+angeles|denver|atlanta|"
    r"california|texas|americas|north\s+america)\b",
    re.IGNORECASE,
)

_VISA_POSITIVE_RE = re.compile(
    r"\b(?:visa\s+sponsor(?:ed|ship)?|sponsors?\s+visa|h-?1b|blue\s+card|"
    r"tier\s+2|skilled\s+worker\s+visa|work\s+permit\s+sponsor(?:ship)?|"
    r"sponsorship\s+available)\b",
    re.IGNORECASE,
)
_VISA_NEGATIVE_RE = re.compile(
    r"\b(?:no|not|unable\s+to|cannot|without|don't|do\s+not)\s+"
    r"(?:offer\s+|provide\s+)?(?:visa\s+)?sponsor(?:ship)?\b",
    re.IGNORECASE,
)
_RELOCATION_RE = re.compile(
    r"\b(?:relocation\s+(?:package|support|assistance|provided|available)|"
    r"relocate\s+to|relocation)\b",
    re.IGNORECASE,
)
_FELLOWSHIP_RE = re.compile(r"\b(?:fellowship|fellow)\b", re.IGNORECASE)
_REMOTE_RE = re.compile(
    r"\b(?:remote|anywhere|worldwide|work\s+from\s+home|wfh|distributed)\b",
    re.IGNORECASE,
)

_INTERN_RE = re.compile(
    r"\b(?:intern(?:ship)?|co-?op|apprentice(?:ship)?)\b", re.IGNORECASE
)
_CONTRACT_RE = re.compile(r"\b(?:contract(?:or)?|freelance)\b", re.IGNORECASE)
_PART_TIME_RE = re.compile(r"\bpart[\s_-]?time\b", re.IGNORECASE)
_FRESHER_RE = re.compile(
    r"\b(?:fresher|entry[\s-]?level|graduate|new\s+grad|trainee)\b", re.IGNORECASE
)
_SENIOR_RE = re.compile(
    r"\b(?:senior|sr\.?|staff|principal|lead|architect|head\s+of|manager|director)\b",
    re.IGNORECASE,
)
_JUNIOR_RE = re.compile(r"\b(?:junior|jr\.?|associate)\b", re.IGNORECASE)
_MID_RE = re.compile(r"\b(?:mid[\s-]?level|intermediate)\b", re.IGNORECASE)

_TECH_RELEVANCE_RE = re.compile(
    r"\b(?:software|developer|engineer|engineering|backend|frontend|full[\s-]?stack|"
    r"mobile|android|ios|kotlin|swift|flutter|python|java|javascript|typescript|"
    r"react|node|data|ml|ai|machine\s+learning|devops|cloud|sre|security|qa|"
    r"design|ui|ux|product|intern(?:ship)?|fellow(?:ship)?)\b",
    re.IGNORECASE,
)

_CURRENCY_SYMBOLS: dict[str, str] = {
    "USD": "$",
    "EUR": "€",
    "GBP": "£",
    "INR": "₹",
}


@dataclass(slots=True)
class NormalizedJob:
    external_id: str
    title: str
    company: str
    level: str
    type: str
    location: str
    region_tag: str
    global_perk: str
    country_format: str
    salary: str
    source: str
    source_url: str
    description: str
    skills: list[str] = field(default_factory=list)
    match_reason: str = ""
    is_hidden_job: bool = False
    is_featured: bool = False
    total_questions: int = 6


def _clean_text(raw: Any, max_length: int) -> str:
    if raw is None or not isinstance(raw, str):
        return ""
    return sanitize_job_text(html.unescape(raw), max_length=max_length)


def _norm_key_part(value: str) -> str:
    return _WHITESPACE_RE.sub(" ", (value or "").strip().lower())


def _sanitize_url(raw_url: Any) -> str:
    if not raw_url or not isinstance(raw_url, str):
        return ""
    candidate = raw_url.strip()
    if not candidate or len(candidate) > 500:
        return ""
    if any(ch.isspace() or ord(ch) < 32 for ch in candidate):
        return ""
    try:
        parsed = urlsplit(candidate)
    except ValueError:
        return ""
    if parsed.scheme.lower() not in ("http", "https") or not parsed.netloc:
        return ""
    return candidate


def _clean_tags(raw_tags: Any) -> list[str]:
    if not isinstance(raw_tags, list):
        return []
    cleaned: list[str] = []
    for tag in raw_tags:
        if isinstance(tag, str):
            text = _clean_text(tag, max_length=80)
            if text:
                cleaned.append(text)
    return cleaned


def compute_dedupe_key(company: str, title: str, location: str) -> tuple[str, str, str]:
    """Return normalized lowercase (company, title, location) tuple for cross-feed dedup."""
    return (
        _norm_key_part(company),
        _norm_key_part(title),
        _norm_key_part(location),
    )


def make_external_id(
    source: str,
    company: str,
    title: str,
    location: str,
    raw_id: str = "",
) -> str:
    """Compute a deterministic 24-char SHA-256 hex ID for cross-feed deduplication."""
    c, t, l = compute_dedupe_key(company, title, location)
    if c or t:
        canonical = f"{c}|{t}|{l}"
    else:
        canonical = f"{_norm_key_part(source)}|{_norm_key_part(raw_id)}"
    return hashlib.sha256(canonical.encode("utf-8")).hexdigest()[:24]


def infer_region_and_country(location: str, description: str) -> tuple[str, str]:
    """Map job location/description into (region_tag, country_format)."""
    loc = location or ""
    if loc:
        if _INDIA_RE.search(loc):
            return ("India", "India")
        if _UK_RE.search(loc):
            return ("Global", "UK")
        if _EU_RE.search(loc):
            return ("Global", "EU")
        if _US_LOC_RE.search(loc):
            return ("Global", "US")

    desc = description or ""
    if desc:
        if _INDIA_RE.search(desc):
            return ("India", "India")
        if _UK_RE.search(desc):
            return ("Global", "UK")
        if _EU_RE.search(desc):
            return ("Global", "EU")
        if _US_DESC_RE.search(desc):
            return ("Global", "US")

    return ("Global", "US")


def infer_global_perk(text: str, is_remote: bool, visa_flag: bool = False) -> str:
    """Classify top global opportunity perk in strict priority order."""
    content = text or ""
    if visa_flag:
        return "Visa Sponsored"
    if _VISA_POSITIVE_RE.search(content) and not _VISA_NEGATIVE_RE.search(content):
        return "Visa Sponsored"
    if _RELOCATION_RE.search(content):
        return "Relocation"
    if _FELLOWSHIP_RE.search(content):
        return "Fellowship"
    if is_remote or _REMOTE_RE.search(content):
        return "Remote"
    return ""


def infer_type_and_level(
    title: str,
    raw_type: str,
    tags: list[str],
) -> tuple[str, str]:
    """Classify employment type and seniority level from sanitized metadata."""
    combined = " ".join([title or "", raw_type or "", *(tags or [])])

    if _INTERN_RE.search(combined):
        job_type = "Internship"
    elif _FELLOWSHIP_RE.search(combined):
        job_type = "Fellowship"
    elif _CONTRACT_RE.search(combined):
        job_type = "Contract"
    elif _PART_TIME_RE.search(combined):
        job_type = "Part-time"
    else:
        job_type = "Full-time"

    if job_type == "Fellowship" or _FELLOWSHIP_RE.search(title or ""):
        level = "Fellow"
    elif job_type == "Internship" or _FRESHER_RE.search(combined):
        level = "Fresher"
    elif _SENIOR_RE.search(combined):
        level = "Senior"
    elif _JUNIOR_RE.search(combined):
        level = "Junior"
    elif _MID_RE.search(combined):
        level = "Mid"
    else:
        level = "Mid"

    return (job_type, level)


def _parse_positive_amount(value: Any) -> float | None:
    if value is None or isinstance(value, bool):
        return None
    if isinstance(value, (int, float)):
        num = float(value)
    elif isinstance(value, str):
        cleaned = value.strip().replace(",", "")
        if not cleaned:
            return None
        try:
            num = float(cleaned)
        except ValueError:
            return None
    else:
        return None
    return num if num > 0 else None


def _format_amount(amount: float, symbol: str) -> str:
    if amount >= 1000 and amount % 1000 == 0:
        return f"{symbol}{int(amount // 1000)}K"
    if amount.is_integer():
        return f"{symbol}{int(amount):,}"
    return f"{symbol}{amount:,.0f}"


def format_salary(
    raw_salary: str | None,
    min_val: Any = None,
    max_val: Any = None,
    currency: str = "",
) -> str:
    """Return a clean human-readable salary string or 'Not disclosed'."""
    cleaned_raw = _clean_text(raw_salary, max_length=120) if raw_salary else ""
    if cleaned_raw:
        return cleaned_raw

    low = _parse_positive_amount(min_val)
    high = _parse_positive_amount(max_val)
    if low is None and high is None:
        return "Not disclosed"

    code = (currency or "").strip().upper()
    symbol = _CURRENCY_SYMBOLS.get(code, f"{code} " if code else "$")
    if low is not None and high is not None:
        if low > high:
            low, high = high, low
        if low == high:
            result = f"{_format_amount(low, symbol)} / Yr"
        else:
            result = f"{_format_amount(low, symbol)} - {_format_amount(high, symbol)} / Yr"
    elif low is not None:
        result = f"{_format_amount(low, symbol)}+ / Yr"
    else:
        assert high is not None
        result = f"Up to {_format_amount(high, symbol)} / Yr"
    return result[:120]


def build_match_reason(
    title: str,
    skills: list[str],
    global_perk: str,
    region_tag: str,
) -> str:
    """Build a concise 1-line summary referencing extracted skills and perk."""
    perk_label = global_perk or region_tag or "Global"
    if skills:
        skill_text = ", ".join(skills[:3])
        return f"Aligns with {skill_text} · {perk_label} ({region_tag})."
    short_title = (title or "this role").strip()[:60]
    return f"Relevant opening for {short_title} · {perk_label} ({region_tag})."


def normalize_raw_job(
    *,
    source: str,
    title: str | None,
    company: str | None,
    location: str | None = "",
    description: str | None = "",
    raw_salary: str | None = None,
    salary_min: Any = None,
    salary_max: Any = None,
    currency: str = "",
    raw_type: str | None = "",
    source_url: str | None = "",
    tags: list[str] | None = None,
    is_remote: bool = False,
    visa_flag: bool = False,
    is_hidden_job: bool = False,
    is_featured: bool = False,
    raw_id: str = "",
    total_questions: int = 6,
) -> NormalizedJob:
    """Sanitize untrusted job fields, extract skills, infer tags, and return NormalizedJob."""
    clean_source = _clean_text(source, max_length=80) or "External Feed"
    clean_title = _clean_text(title, max_length=240)
    clean_company = _clean_text(company, max_length=240)
    clean_location = _clean_text(location, max_length=200) or (
        "Remote" if is_remote else "Global"
    )
    clean_description = _clean_text(description, max_length=4000)
    clean_raw_type = _clean_text(raw_type, max_length=80)
    clean_tags = _clean_tags(tags or [])
    clean_salary = format_salary(
        raw_salary, min_val=salary_min, max_val=salary_max, currency=currency
    )
    valid_url = _sanitize_url(source_url)

    skill_blob = "\n".join(
        part for part in (clean_title, " ".join(clean_tags), clean_description) if part
    )
    skills = extract_skills(skill_blob, max_skills=12)

    region_tag, country_format = infer_region_and_country(
        clean_location, clean_description
    )
    job_type, level = infer_type_and_level(clean_title, clean_raw_type, clean_tags)
    perk_blob = "\n".join(
        part
        for part in (
            clean_title,
            clean_raw_type,
            clean_location,
            " ".join(clean_tags),
            clean_description,
        )
        if part
    )
    global_perk = infer_global_perk(perk_blob, is_remote=is_remote, visa_flag=visa_flag)
    match_reason = build_match_reason(clean_title, skills, global_perk, region_tag)
    external_id = make_external_id(
        clean_source, clean_company, clean_title, clean_location, raw_id=str(raw_id or "")
    )

    return NormalizedJob(
        external_id=external_id,
        title=clean_title,
        company=clean_company,
        level=level,
        type=job_type,
        location=clean_location,
        region_tag=region_tag,
        global_perk=global_perk,
        country_format=country_format,
        salary=clean_salary,
        source=clean_source,
        source_url=valid_url,
        description=clean_description,
        skills=skills,
        match_reason=match_reason,
        is_hidden_job=bool(is_hidden_job),
        is_featured=bool(is_featured),
        total_questions=max(1, int(total_questions)),
    )


async def _get_json(client: httpx.AsyncClient, url: str) -> Any:
    response = await client.get(
        url,
        headers=_DEFAULT_HEADERS,
        timeout=settings.scraper_timeout_seconds,
    )
    response.raise_for_status()
    return response.json()


async def fetch_remotive(
    client: httpx.AsyncClient, limit: int = 25
) -> list[NormalizedJob]:
    """Fetch and normalize jobs from the public Remotive JSON API."""
    if limit <= 0:
        return []
    payload = await _get_json(client, _REMOTIVE_URL)
    raw_jobs = payload.get("jobs", []) if isinstance(payload, dict) else []
    if not isinstance(raw_jobs, list):
        return []

    dict_jobs = [
        item
        for item in raw_jobs
        if isinstance(item, dict) and item.get("title") and item.get("company_name")
    ]
    preferred = [
        item
        for item in dict_jobs
        if _TECH_RELEVANCE_RE.search(
            " ".join(
                str(part)
                for part in (
                    item.get("category", ""),
                    item.get("title", ""),
                    " ".join(t for t in (item.get("tags") or []) if isinstance(t, str)),
                )
            )
        )
    ]
    selected = (preferred or dict_jobs)[:limit]

    results: list[NormalizedJob] = []
    for item in selected:
        results.append(
            normalize_raw_job(
                source="Remotive",
                title=item.get("title"),
                company=item.get("company_name"),
                location=item.get("candidate_required_location") or "Remote",
                description=item.get("description") or "",
                raw_salary=item.get("salary"),
                raw_type=item.get("job_type") or "",
                source_url=item.get("url") or "",
                tags=item.get("tags") if isinstance(item.get("tags"), list) else [],
                is_remote=True,
                raw_id=str(item.get("id") or ""),
            )
        )
    return [job for job in results if job.title and job.company]


async def fetch_arbeitnow(
    client: httpx.AsyncClient, limit: int = 25
) -> list[NormalizedJob]:
    """Fetch and normalize jobs from the public Arbeitnow job board API."""
    if limit <= 0:
        return []
    payload = await _get_json(client, _ARBEITNOW_URL)
    raw_jobs = payload.get("data", []) if isinstance(payload, dict) else []
    if not isinstance(raw_jobs, list):
        return []

    results: list[NormalizedJob] = []
    for item in raw_jobs:
        if not isinstance(item, dict):
            continue
        if not item.get("title") or not item.get("company_name"):
            continue
        job_types = item.get("job_types")
        raw_type = (
            ", ".join(t for t in job_types if isinstance(t, str))
            if isinstance(job_types, list)
            else str(job_types or "")
        )
        results.append(
            normalize_raw_job(
                source="Arbeitnow",
                title=item.get("title"),
                company=item.get("company_name"),
                location=item.get("location") or ("Remote" if item.get("remote") else "EU"),
                description=item.get("description") or "",
                raw_salary=item.get("salary") if isinstance(item.get("salary"), str) else None,
                raw_type=raw_type,
                source_url=item.get("url") or "",
                tags=item.get("tags") if isinstance(item.get("tags"), list) else [],
                is_remote=bool(item.get("remote", False)),
                visa_flag=bool(item.get("visa_sponsorship", False)),
                raw_id=str(item.get("slug") or ""),
            )
        )
        if len(results) >= limit:
            break
    return [job for job in results if job.title and job.company]


async def fetch_remoteok(
    client: httpx.AsyncClient, limit: int = 25
) -> list[NormalizedJob]:
    """Fetch and normalize jobs from the public RemoteOK API, skipping metadata [0]."""
    if limit <= 0:
        return []
    payload = await _get_json(client, _REMOTEOK_URL)
    if not isinstance(payload, list):
        return []

    results: list[NormalizedJob] = []
    for item in payload:
        if not isinstance(item, dict):
            continue
        # RemoteOK element 0 is a legal metadata notice dict without "position".
        position = item.get("position")
        company = item.get("company")
        if not isinstance(position, str) or not position.strip():
            continue
        if not isinstance(company, str) or not company.strip():
            continue
        results.append(
            normalize_raw_job(
                source="RemoteOK",
                title=position,
                company=company,
                location=item.get("location") or "Worldwide",
                description=item.get("description") or "",
                salary_min=item.get("salary_min"),
                salary_max=item.get("salary_max"),
                currency="USD",
                raw_type=item.get("type") if isinstance(item.get("type"), str) else "",
                source_url=item.get("url") or item.get("apply_url") or "",
                tags=item.get("tags") if isinstance(item.get("tags"), list) else [],
                is_remote=True,
                raw_id=str(item.get("id") or item.get("slug") or ""),
            )
        )
        if len(results) >= limit:
            break
    return [job for job in results if job.title and job.company]


def _validate_board_slug(value: Any) -> str | None:
    if not isinstance(value, str):
        return None
    slug = value.strip()
    if not slug or len(slug) > 100 or not _BOARD_SLUG_RE.fullmatch(slug):
        return None
    return slug


async def fetch_greenhouse_board(
    client: httpx.AsyncClient,
    board_token: str,
    limit: int = 20,
) -> list[NormalizedJob]:
    """Fetch and normalize jobs from a public Greenhouse board JSON endpoint."""
    safe_token = _validate_board_slug(board_token)
    if not safe_token or limit <= 0:
        return []

    url = f"{_GREENHOUSE_API_BASE}/{safe_token}/jobs?content=true"
    payload = await _get_json(client, url)
    raw_jobs = payload.get("jobs", []) if isinstance(payload, dict) else []
    if not isinstance(raw_jobs, list):
        return []

    company = safe_token.replace("-", " ").replace("_", " ").title()
    source = f"Greenhouse ({safe_token})"
    results: list[NormalizedJob] = []
    for item in raw_jobs:
        if not isinstance(item, dict):
            continue
        title = item.get("title")
        if not isinstance(title, str) or not title.strip():
            continue
        loc_obj = item.get("location")
        location = (
            loc_obj.get("name", "")
            if isinstance(loc_obj, dict) and isinstance(loc_obj.get("name"), str)
            else ""
        )
        departments = item.get("departments")
        tags = (
            [
                d.get("name", "")
                for d in departments
                if isinstance(d, dict) and isinstance(d.get("name"), str)
            ]
            if isinstance(departments, list)
            else []
        )
        results.append(
            normalize_raw_job(
                source=source,
                title=title,
                company=company,
                location=location or "Global",
                description=item.get("content") or "",
                source_url=item.get("absolute_url") or "",
                tags=tags,
                is_remote="remote" in location.lower(),
                is_hidden_job=True,
                raw_id=str(item.get("id") or ""),
            )
        )
        if len(results) >= limit:
            break
    return [job for job in results if job.title and job.company]


async def fetch_lever_site(
    client: httpx.AsyncClient,
    site: str,
    limit: int = 20,
) -> list[NormalizedJob]:
    """Fetch and normalize jobs from a public Lever postings JSON endpoint."""
    safe_site = _validate_board_slug(site)
    if not safe_site or limit <= 0:
        return []

    url = f"{_LEVER_API_BASE}/{safe_site}?mode=json"
    payload = await _get_json(client, url)
    if not isinstance(payload, list):
        return []

    company = safe_site.replace("-", " ").replace("_", " ").title()
    source = f"Lever ({safe_site})"
    results: list[NormalizedJob] = []
    for item in payload:
        if not isinstance(item, dict):
            continue
        title = item.get("text")
        if not isinstance(title, str) or not title.strip():
            continue
        categories = item.get("categories")
        cat = categories if isinstance(categories, dict) else {}
        location = cat.get("location") if isinstance(cat.get("location"), str) else ""
        commitment = (
            cat.get("commitment") if isinstance(cat.get("commitment"), str) else ""
        )
        workplace_type = (
            item.get("workplaceType")
            if isinstance(item.get("workplaceType"), str)
            else ""
        )
        tags = [
            val
            for val in (cat.get("team"), cat.get("department"), workplace_type)
            if isinstance(val, str) and val.strip()
        ]
        description = item.get("descriptionPlain") or item.get("description") or ""
        results.append(
            normalize_raw_job(
                source=source,
                title=title,
                company=company,
                location=location or ("Remote" if workplace_type.lower() == "remote" else "Global"),
                description=description if isinstance(description, str) else "",
                raw_type=commitment,
                source_url=item.get("hostedUrl") or item.get("applyUrl") or "",
                tags=tags,
                is_remote=(
                    workplace_type.lower() == "remote"
                    or "remote" in location.lower()
                ),
                is_hidden_job=True,
                raw_id=str(item.get("id") or ""),
            )
        )
        if len(results) >= limit:
            break
    return [job for job in results if job.title and job.company]


def _build_seed_job(
    *,
    title: str,
    company: str,
    level: str,
    job_type: str,
    location: str,
    region_tag: str,
    global_perk: str,
    country_format: str,
    salary: str,
    source: str,
    description: str,
    match_reason: str,
    is_hidden_job: bool,
    is_featured: bool,
    total_questions: int,
) -> NormalizedJob:
    clean_title = sanitize_job_text(title, max_length=240)
    clean_company = sanitize_job_text(company, max_length=240)
    clean_location = sanitize_job_text(location, max_length=200)
    clean_description = sanitize_job_text(description, max_length=4000)
    clean_reason = sanitize_job_text(match_reason, max_length=400)
    skills = extract_skills(f"{clean_title}\n{clean_description}", max_skills=12)
    return NormalizedJob(
        external_id=make_external_id(source, clean_company, clean_title, clean_location),
        title=clean_title,
        company=clean_company,
        level=level,
        type=job_type,
        location=clean_location,
        region_tag=region_tag,
        global_perk=global_perk,
        country_format=country_format,
        salary=sanitize_job_text(salary, max_length=120),
        source=sanitize_job_text(source, max_length=80),
        source_url="",
        description=clean_description,
        skills=skills,
        match_reason=clean_reason,
        is_hidden_job=is_hidden_job,
        is_featured=is_featured,
        total_questions=total_questions,
    )


SEED_JOBS: list[NormalizedJob] = [
    _build_seed_job(
        title="iOS App Development Internship",
        company="Celer Commerce",
        level="Fresher",
        job_type="Internship",
        location="Remote, India",
        region_tag="India",
        global_perk="Remote",
        country_format="India",
        salary="₹15K - ₹25K / Mo",
        source="On Internshala",
        description=(
            "Build mobile commerce features with Swift and iOS fundamentals. "
            "Great ramp-up role for freshers with Java, Python, Git, and REST API basics."
        ),
        match_reason=(
            "Your Java/Python basics will help you pick up Swift quickly in this internship."
        ),
        is_hidden_job=False,
        is_featured=True,
        total_questions=7,
    ),
    _build_seed_job(
        title="Full Stack Developer Intern",
        company="Jstack",
        level="Fresher",
        job_type="Internship",
        location="Bhopal, India",
        region_tag="India",
        global_perk="",
        country_format="India",
        salary="₹12K - ₹20K / Mo",
        source="Direct post",
        description=(
            "Hands-on full-stack internship working with Java, Python, HTML, CSS, "
            "JavaScript, SQL, and Git on internal web dashboards."
        ),
        match_reason=(
            "Your knowledge of Java, Python and HTML/CSS aligns with the full-stack tasks."
        ),
        is_hidden_job=True,
        is_featured=False,
        total_questions=5,
    ),
    _build_seed_job(
        title="Junior Android Engineer",
        company="NordStack GmbH",
        level="Junior",
        job_type="Full-time",
        location="Berlin, Germany",
        region_tag="Global",
        global_perk="Visa Sponsored",
        country_format="EU",
        salary="€48K - €58K / Yr",
        source="Relocation",
        description=(
            "Build modern Android applications using Kotlin, Jetpack Compose, Coroutines, "
            "Room, and Retrofit. Full EU Blue Card visa sponsorship and relocation package."
        ),
        match_reason=(
            "Matches your Kotlin skills with full EU Blue Card visa sponsorship."
        ),
        is_hidden_job=False,
        is_featured=True,
        total_questions=6,
    ),
    _build_seed_job(
        title="Open Source AI Fellowship",
        company="Foundry Labs",
        level="Fellow",
        job_type="Fellowship",
        location="London, UK",
        region_tag="Global",
        global_perk="Fellowship",
        country_format="UK",
        salary="£3,200 / Mo",
        source="Direct post",
        description=(
            "12-week paid open-source AI fellowship focused on Python, FastAPI, PyTorch, "
            "machine learning evaluation, and NLP tooling."
        ),
        match_reason=(
            "Python & backend fundamentals qualify you for the 12-week paid fellowship."
        ),
        is_hidden_job=True,
        is_featured=False,
        total_questions=5,
    ),
    _build_seed_job(
        title="Backend Python & FastAPI Engineer",
        company="Kestrel Cloud",
        level="Junior",
        job_type="Full-time",
        location="Remote, India",
        region_tag="India",
        global_perk="Remote",
        country_format="India",
        salary="₹10L - ₹16L / Yr",
        source="Direct post",
        description=(
            "Design resilient async microservices with Python, FastAPI, PostgreSQL, "
            "Docker, CI/CD, and REST API best practices for distributed teams."
        ),
        match_reason=(
            "Strong fit for Python, FastAPI, and SQL API builders seeking remote India work."
        ),
        is_hidden_job=True,
        is_featured=False,
        total_questions=6,
    ),
    _build_seed_job(
        title="Full-Stack Engineer (US Remote)",
        company="Verve Systems",
        level="Mid",
        job_type="Full-time",
        location="Remote, US",
        region_tag="Global",
        global_perk="Relocation",
        country_format="US",
        salary="$95K - $120K / Yr",
        source="RemoteOK",
        description=(
            "Ship customer-facing web products using TypeScript, React, Next.js, Node.js, "
            "PostgreSQL, and AWS. Optional relocation assistance available."
        ),
        match_reason=(
            "Aligns with full-stack TypeScript/React roles with optional US relocation."
        ),
        is_hidden_job=False,
        is_featured=False,
        total_questions=6,
    ),
]


def _job_richness(job: NormalizedJob) -> tuple[int, int, int, int]:
    has_salary = 1 if job.salary and job.salary != "Not disclosed" else 0
    is_hidden = 1 if job.is_hidden_job else 0
    return (has_salary, is_hidden, len(job.description or ""), len(job.skills or []))


def deduplicate_jobs(jobs: list[NormalizedJob]) -> list[NormalizedJob]:
    """Deduplicate by normalized (company, title, location) and external_id, keeping richest."""
    slots: list[NormalizedJob | None] = []
    by_ext: dict[str, int] = {}
    by_key: dict[tuple[str, str, str], int] = {}

    for job in jobs:
        if not job.external_id:
            continue
        key = compute_dedupe_key(job.company, job.title, job.location)
        idx_ext = by_ext.get(job.external_id)
        idx_key = by_key.get(key) if (key[0] or key[1]) else None

        if idx_ext is None and idx_key is None:
            new_idx = len(slots)
            slots.append(job)
            by_ext[job.external_id] = new_idx
            if key[0] or key[1]:
                by_key[key] = new_idx
            continue

        if idx_ext is not None and idx_key is not None and idx_ext != idx_key:
            keep_idx, drop_idx = (
                (idx_ext, idx_key)
                if _job_richness(slots[idx_ext]) >= _job_richness(slots[idx_key])  # type: ignore[arg-type]
                else (idx_key, idx_ext)
            )
            dropped = slots[drop_idx]
            slots[drop_idx] = None
            if dropped is not None:
                if by_ext.get(dropped.external_id) == drop_idx:
                    by_ext[dropped.external_id] = keep_idx
                dropped_key = compute_dedupe_key(
                    dropped.company, dropped.title, dropped.location
                )
                if by_key.get(dropped_key) == drop_idx:
                    by_key[dropped_key] = keep_idx
            target_idx = keep_idx
        else:
            target_idx = idx_ext if idx_ext is not None else idx_key  # type: ignore[assignment]

        existing = slots[target_idx]
        if existing is None or _job_richness(job) > _job_richness(existing):
            slots[target_idx] = job
        by_ext[job.external_id] = target_idx
        if key[0] or key[1]:
            by_key[key] = target_idx

    return [item for item in slots if item is not None]


def upsert_jobs(db: Session, jobs: list[NormalizedJob]) -> tuple[int, int, int]:
    """Batch-upsert jobs by external_id in one transaction without overwriting is_saved."""
    deduped = deduplicate_jobs(jobs)
    skipped = max(0, len(jobs) - len(deduped))
    if not deduped:
        return (0, 0, skipped)

    ext_ids = [job.external_id for job in deduped]
    candidate_ids = [job.external_id[:20] for job in deduped]

    existing_rows = db.scalars(
        select(JobModel).where(JobModel.external_id.in_(ext_ids))
    ).all()
    existing_by_ext = {row.external_id: row for row in existing_rows}

    taken_ids = set(
        db.scalars(select(JobModel.id).where(JobModel.id.in_(candidate_ids))).all()
    )

    inserted = 0
    updated = 0
    now = datetime.now(timezone.utc)

    for job in deduped:
        existing = existing_by_ext.get(job.external_id)
        if existing is not None:
            changed = False
            new_skills = list(job.skills or [])
            mutable_updates: tuple[tuple[str, Any], ...] = (
                ("salary", job.salary),
                ("description", job.description),
                ("skills", new_skills),
                ("match_reason", job.match_reason),
                ("source_url", job.source_url),
                ("global_perk", job.global_perk),
                ("region_tag", job.region_tag),
                ("country_format", job.country_format),
            )
            for attr, value in mutable_updates:
                current = getattr(existing, attr)
                if attr == "skills":
                    if list(current or []) != value:
                        setattr(existing, attr, value)
                        changed = True
                elif current != value:
                    setattr(existing, attr, value)
                    changed = True
            if changed:
                existing.updated_at = now
                updated += 1
            else:
                skipped += 1
            continue

        row_id = job.external_id[:20]
        if row_id in taken_ids:
            row_id = job.external_id
        taken_ids.add(row_id)

        db.add(
            JobModel(
                id=row_id,
                external_id=job.external_id,
                title=job.title,
                company=job.company,
                level=job.level,
                type=job.type,
                location=job.location,
                region_tag=job.region_tag,
                global_perk=job.global_perk,
                country_format=job.country_format,
                salary=job.salary,
                source=job.source,
                source_url=job.source_url,
                description=job.description,
                skills=list(job.skills or []),
                match_reason=job.match_reason,
                is_hidden_job=job.is_hidden_job,
                is_featured=job.is_featured,
                is_saved=False,
                total_questions=job.total_questions,
                created_at=now,
                updated_at=now,
            )
        )
        inserted += 1

    db.commit()
    return (inserted, updated, skipped)


def _safe_error(label: str, exc: BaseException) -> str:
    return f"{label}: {type(exc).__name__}"


async def _fetch_greenhouse_all(
    client: httpx.AsyncClient,
    boards: list[str],
    limit: int,
) -> tuple[list[NormalizedJob], list[str]]:
    if not boards:
        return ([], [])
    results = await asyncio.gather(
        *(fetch_greenhouse_board(client, board, limit=limit) for board in boards),
        return_exceptions=True,
    )
    collected: list[NormalizedJob] = []
    errors: list[str] = []
    for board, outcome in zip(boards, results):
        if isinstance(outcome, BaseException):
            errors.append(_safe_error(f"greenhouse/{board}", outcome))
        else:
            collected.extend(outcome)
    return (collected, errors)


async def _fetch_lever_all(
    client: httpx.AsyncClient,
    sites: list[str],
    limit: int,
) -> tuple[list[NormalizedJob], list[str]]:
    if not sites:
        return ([], [])
    results = await asyncio.gather(
        *(fetch_lever_site(client, site, limit=limit) for site in sites),
        return_exceptions=True,
    )
    collected: list[NormalizedJob] = []
    errors: list[str] = []
    for site, outcome in zip(sites, results):
        if isinstance(outcome, BaseException):
            errors.append(_safe_error(f"lever/{site}", outcome))
        else:
            collected.extend(outcome)
    return (collected, errors)


async def sync_all_jobs(
    db: Session,
    sources: list[str] | None = None,
    max_per_source: int = 25,
    use_seed_fallback: bool = True,
    client: httpx.AsyncClient | None = None,
) -> dict[str, Any]:
    """Run selected scrapers concurrently, isolate failures, dedupe, and upsert."""
    limit = max(1, min(int(max_per_source), 100))
    raw_sources = (
        ["remotive", "arbeitnow", "remoteok", "greenhouse", "lever"]
        if sources is None
        else sources
    )
    selected: list[str] = []
    for item in raw_sources:
        name = str(item).strip().lower()
        if name and name not in selected:
            selected.append(name)

    source_counts: dict[str, int] = {}
    errors: list[str] = []
    collected: list[NormalizedJob] = []

    async def _run_with_client(http_client: httpx.AsyncClient) -> None:
        task_names: list[str] = []
        coros: list[Any] = []
        for name in selected:
            if name == "remotive":
                task_names.append(name)
                coros.append(fetch_remotive(http_client, limit=limit))
            elif name == "arbeitnow":
                task_names.append(name)
                coros.append(fetch_arbeitnow(http_client, limit=limit))
            elif name == "remoteok":
                task_names.append(name)
                coros.append(fetch_remoteok(http_client, limit=limit))
            elif name == "greenhouse":
                task_names.append(name)
                coros.append(
                    _fetch_greenhouse_all(
                        http_client, settings.greenhouse_boards_list(), limit=limit
                    )
                )
            elif name == "lever":
                task_names.append(name)
                coros.append(
                    _fetch_lever_all(
                        http_client, settings.lever_sites_list(), limit=limit
                    )
                )
            else:
                errors.append(f"{name}: unsupported source")

        if not coros:
            return

        outcomes = await asyncio.gather(*coros, return_exceptions=True)
        for name, outcome in zip(task_names, outcomes):
            if isinstance(outcome, BaseException):
                source_counts[name] = 0
                errors.append(_safe_error(name, outcome))
            elif name in ("greenhouse", "lever"):
                board_jobs, board_errors = outcome
                source_counts[name] = len(board_jobs)
                collected.extend(board_jobs)
                errors.extend(board_errors)
            else:
                source_counts[name] = len(outcome)
                collected.extend(outcome)

    if client is not None:
        await _run_with_client(client)
    else:
        async with httpx.AsyncClient(
            timeout=settings.scraper_timeout_seconds,
            headers=_DEFAULT_HEADERS,
            follow_redirects=True,
        ) as owned_client:
            await _run_with_client(owned_client)

    merged = deduplicate_jobs(collected)
    existing_count = db.scalar(select(func.count()).select_from(JobModel)) or 0
    if not merged and use_seed_fallback and existing_count == 0:
        merged = list(SEED_JOBS)
        source_counts["seed"] = len(SEED_JOBS)

    inserted, updated, skipped = upsert_jobs(db, merged)
    # Count duplicates dropped before upsert when remote results existed.
    if collected:
        skipped += max(0, len(collected) - len(merged))

    total_jobs = db.scalar(select(func.count()).select_from(JobModel)) or 0
    return {
        "inserted": inserted,
        "updated": updated,
        "skipped": skipped,
        "total_jobs": total_jobs,
        "source_counts": source_counts,
        "errors": errors,
    }


def seed_jobs_if_empty(db: Session) -> int:
    """Seed curated starter roles into an empty database during app startup."""
    existing_count = db.scalar(select(func.count()).select_from(JobModel)) or 0
    if existing_count > 0:
        return 0
    inserted, _, _ = upsert_jobs(db, list(SEED_JOBS))
    return inserted
