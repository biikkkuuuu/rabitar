from __future__ import annotations

import html
import io
from pathlib import Path
import re
from uuid import uuid4
import zipfile
import zlib

from fastapi import APIRouter, Depends, File, Form, HTTPException, UploadFile
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.sanitizer import extract_skills, sanitize_job_text
from app.db.database import get_db
from app.db.models import ResumeVersionModel, UserProfileModel
from app.schemas.schemas import ResumeUploadResponse, UserProfilePayload

router = APIRouter(tags=["profile"])

_ALLOWED_EXTENSIONS: frozenset[str] = frozenset({".pdf", ".docx", ".doc", ".txt"})
_PDF_MAGIC = b"%PDF"
_DOCX_MAGIC = b"PK\x03\x04"

_MAX_DOCX_ENTRIES = 200
_MAX_ENTRY_UNCOMPRESSED_BYTES = 262_144  # 256 KB
_MAX_TOTAL_UNCOMPRESSED_BYTES = 2_097_152  # 2 MB
_MAX_PDF_STREAMS = 30
_MAX_LIST_ITEMS = 50

_DEFAULT_FALLBACK_SKILLS: list[str] = ["kotlin", "python", "java", "html", "css"]
_COUNTRY_FORMAT_MAP: dict[str, str] = {
    "india": "India",
    "us": "US",
    "uk": "UK",
    "eu": "EU",
}

_XML_TAG_RE = re.compile(r"<[^>]+>")
_PRINTABLE_ASCII_RE = re.compile(rb"[\x20-\x7e]{4,}")
_PDF_STREAM_RE = re.compile(rb"stream\r?\n([\s\S]*?)\r?\nendstream")
_CONTROL_CHAR_RE = re.compile(r"[\x00-\x1f\x7f]")


def _normalize_country_format(value: str | None) -> str:
    cleaned = sanitize_job_text(value, max_length=32).strip().lower()
    return _COUNTRY_FORMAT_MAP.get(cleaned, "India")


def _sanitize_display_filename(raw_name: str | None) -> str:
    base = Path(raw_name or "resume.pdf").name
    cleaned = _CONTROL_CHAR_RE.sub("", base).strip()
    if not cleaned or cleaned in (".", ".."):
        return "resume.pdf"
    return cleaned[:240]


def _sanitize_string_list(
    values: list[str],
    *,
    max_items: int = _MAX_LIST_ITEMS,
    max_item_length: int = 240,
) -> list[str]:
    cleaned: list[str] = []
    seen: set[str] = set()
    for raw in values:
        item = sanitize_job_text(raw, max_length=max_item_length)
        if not item:
            continue
        key = item.lower()
        if key in seen:
            continue
        seen.add(key)
        cleaned.append(item)
        if len(cleaned) >= max_items:
            break
    return cleaned


def _profile_to_payload(model: UserProfileModel) -> UserProfilePayload:
    return UserProfilePayload(
        name=model.name,
        role=model.role,
        phone=model.phone,
        location=model.location,
        email=model.email,
        work_type=model.work_type,
        field=model.field,
        preferred_location=model.preferred_location,
        stage=model.stage,
        preferred_cv_format=model.preferred_cv_format,
        resume_name=model.resume_name,
        skills=list(model.skills or []),
        experience=list(model.experience or []),
        education=list(model.education or []),
    )


def _is_docx_text_entry(filename: str) -> bool:
    normalized = filename.replace("\\", "/").lower()
    if ".." in normalized.split("/"):
        return False
    if normalized == "word/document.xml":
        return True
    if normalized.startswith("word/header") and normalized.endswith(".xml"):
        return True
    if normalized.startswith("word/footer") and normalized.endswith(".xml"):
        return True
    return False


def _extract_docx_text(data: bytes) -> str:
    try:
        zf = zipfile.ZipFile(io.BytesIO(data))
    except zipfile.BadZipFile:
        raise HTTPException(
            status_code=400, detail="Invalid DOCX archive."
        ) from None

    with zf:
        infos = zf.infolist()
        if len(infos) > _MAX_DOCX_ENTRIES:
            raise HTTPException(
                status_code=400,
                detail="DOCX archive contains too many entries.",
            )

        total_declared = 0
        for info in infos:
            if info.file_size > _MAX_TOTAL_UNCOMPRESSED_BYTES:
                raise HTTPException(
                    status_code=400,
                    detail="DOCX entry exceeds safe uncompressed size limit.",
                )
            total_declared += max(0, info.file_size)
            if total_declared > _MAX_TOTAL_UNCOMPRESSED_BYTES:
                raise HTTPException(
                    status_code=400,
                    detail="DOCX archive exceeds safe total uncompressed size limit.",
                )

        parts: list[str] = []
        total_read = 0
        for info in infos:
            if info.is_dir() or not _is_docx_text_entry(info.filename):
                continue
            with zf.open(info, "r") as member:
                chunk = member.read(_MAX_ENTRY_UNCOMPRESSED_BYTES + 1)
            if len(chunk) > _MAX_ENTRY_UNCOMPRESSED_BYTES:
                raise HTTPException(
                    status_code=400,
                    detail="DOCX XML entry exceeds safe extraction limit.",
                )
            total_read += len(chunk)
            if total_read > _MAX_TOTAL_UNCOMPRESSED_BYTES:
                raise HTTPException(
                    status_code=400,
                    detail="DOCX extracted content exceeds safe size limit.",
                )
            xml_text = chunk.decode("utf-8", errors="ignore")
            stripped = html.unescape(_XML_TAG_RE.sub(" ", xml_text))
            if stripped.strip():
                parts.append(stripped)

        return "\n".join(parts)


def _extract_pdf_text(data: bytes) -> str:
    chunks: list[str] = []
    total_decompressed = 0

    for match in _PDF_STREAM_RE.finditer(data):
        if len(chunks) >= _MAX_PDF_STREAMS:
            break
        raw_stream = match.group(1)
        try:
            decompressor = zlib.decompressobj()
            inflated = decompressor.decompress(
                raw_stream, max_length=_MAX_ENTRY_UNCOMPRESSED_BYTES
            )
        except zlib.error:
            continue

        if inflated:
            total_decompressed += len(inflated)
            if total_decompressed > _MAX_TOTAL_UNCOMPRESSED_BYTES:
                break
            runs = _PRINTABLE_ASCII_RE.findall(inflated)
            if runs:
                chunks.append(" ".join(r.decode("ascii", errors="ignore") for r in runs))

    direct_runs = _PRINTABLE_ASCII_RE.findall(data[:_MAX_TOTAL_UNCOMPRESSED_BYTES])
    if direct_runs:
        chunks.append(" ".join(r.decode("ascii", errors="ignore") for r in direct_runs))

    return "\n".join(chunks)


def _extract_resume_text(data: bytes, ext: str) -> str:
    if ext == ".docx":
        return _extract_docx_text(data)
    if ext == ".pdf":
        return _extract_pdf_text(data)
    return data.decode("utf-8", errors="ignore")


@router.get("/profile", response_model=UserProfilePayload, response_model_by_alias=True)
def get_profile(db: Session = Depends(get_db)) -> UserProfilePayload:
    model = db.get(UserProfileModel, "default")
    if model is None:
        return UserProfilePayload()
    return _profile_to_payload(model)


@router.put("/profile", response_model=UserProfilePayload, response_model_by_alias=True)
def upsert_profile(
    payload: UserProfilePayload,
    db: Session = Depends(get_db),
) -> UserProfilePayload:
    model = db.get(UserProfileModel, "default")
    if model is None:
        model = UserProfileModel(id="default")
        db.add(model)

    model.name = sanitize_job_text(payload.name, max_length=160)
    model.role = sanitize_job_text(payload.role, max_length=160) or "Android Developer"
    model.phone = sanitize_job_text(payload.phone, max_length=64)
    model.location = sanitize_job_text(payload.location, max_length=160)
    model.email = sanitize_job_text(payload.email, max_length=240)
    model.work_type = sanitize_job_text(payload.work_type, max_length=64)
    model.field = sanitize_job_text(payload.field, max_length=120)
    model.preferred_location = sanitize_job_text(
        payload.preferred_location, max_length=160
    )
    model.stage = sanitize_job_text(payload.stage, max_length=80)
    model.preferred_cv_format = _normalize_country_format(payload.preferred_cv_format)
    model.resume_name = _sanitize_display_filename(payload.resume_name)
    model.skills = _sanitize_string_list(payload.skills, max_item_length=80)
    model.experience = _sanitize_string_list(
        payload.experience, max_items=30, max_item_length=400
    )
    model.education = _sanitize_string_list(
        payload.education, max_items=30, max_item_length=400
    )

    db.commit()
    db.refresh(model)
    return _profile_to_payload(model)


@router.post(
    "/resumes/upload",
    response_model=ResumeUploadResponse,
    response_model_by_alias=True,
)
async def upload_resume(
    file: UploadFile = File(...),
    country_format: str = Form("India"),
    db: Session = Depends(get_db),
) -> ResumeUploadResponse:
    try:
        display_name = _sanitize_display_filename(file.filename)
        ext = Path(display_name).suffix.lower()
        if ext not in _ALLOWED_EXTENSIONS:
            raise HTTPException(
                status_code=400,
                detail="Unsupported file format. Allowed extensions: .pdf, .docx, .doc, .txt.",
            )

        max_bytes = settings.max_upload_bytes
        raw_bytes = await file.read(max_bytes + 1)
        if len(raw_bytes) > max_bytes:
            raise HTTPException(
                status_code=413,
                detail=f"Uploaded file exceeds maximum allowed size of {max_bytes} bytes.",
            )
        if not raw_bytes:
            raise HTTPException(status_code=400, detail="Uploaded file is empty.")

        if ext == ".pdf" and not raw_bytes.startswith(_PDF_MAGIC):
            raise HTTPException(
                status_code=400,
                detail="File content does not match a valid PDF header.",
            )
        if ext == ".docx" and not raw_bytes.startswith(_DOCX_MAGIC):
            raise HTTPException(
                status_code=400,
                detail="File content does not match a valid DOCX archive header.",
            )

        extracted_raw = _extract_resume_text(raw_bytes, ext)
        cleaned_text = sanitize_job_text(extracted_raw, max_length=20_000)
        skills = extract_skills(cleaned_text)
        if not skills:
            skills = list(_DEFAULT_FALLBACK_SKILLS)

        clean_country = _normalize_country_format(country_format)

        upload_root = Path(settings.upload_dir).resolve()
        upload_root.mkdir(parents=True, exist_ok=True)
        dest_path = (upload_root / f"{uuid4().hex}{ext}").resolve()
        if dest_path.parent != upload_root:
            raise HTTPException(status_code=400, detail="Invalid upload destination.")
        dest_path.write_bytes(raw_bytes)

        profile = db.get(UserProfileModel, "default")
        if profile is None:
            profile = UserProfileModel(id="default")
            db.add(profile)
        profile.resume_name = display_name
        profile.skills = skills
        profile.preferred_cv_format = clean_country

        existing_versions = db.scalar(
            select(func.count()).select_from(ResumeVersionModel)
        ) or 0
        version_tag = f"v1.{existing_versions + 1} · {clean_country}"

        resume_row = ResumeVersionModel(
            version_tag=version_tag,
            target_role=profile.role or "",
            company="",
            country_format=clean_country,
            original_filename=display_name,
            stored_path=str(dest_path),
            detected_format=ext.lstrip("."),
            extracted_skills=skills,
        )
        db.add(resume_row)
        db.commit()
        db.refresh(resume_row)

        return ResumeUploadResponse(
            id=resume_row.id,
            version_tag=resume_row.version_tag,
            resume_name=display_name,
            detected_format=resume_row.detected_format,
            extracted_skills=list(resume_row.extracted_skills or []),
            country_format=resume_row.country_format,
            created_at=resume_row.created_at,
        )
    finally:
        await file.close()
