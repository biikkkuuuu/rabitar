from __future__ import annotations

from typing import Any

from fastapi import APIRouter, Body, Depends, HTTPException, Query
from sqlalchemy import func, or_, select
from sqlalchemy.orm import Session

from app.db.database import get_db
from app.db.models import JobModel, UserProfileModel
from app.schemas.schemas import JobListResponse, JobOut, JobSyncRequest, JobSyncResponse
from app.services.ai_router import score_job
from app.services.scrapers import sync_all_jobs

router = APIRouter(prefix="/jobs", tags=["jobs"])


def _escape_like(value: str) -> str:
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")


def _profile_dict(db: Session) -> dict[str, Any]:
    profile = db.get(UserProfileModel, "default")
    if profile is None:
        return {}
    return {
        "name": profile.name,
        "role": profile.role,
        "phone": profile.phone,
        "location": profile.location,
        "email": profile.email,
        "work_type": profile.work_type,
        "field": profile.field,
        "preferred_location": profile.preferred_location,
        "stage": profile.stage,
        "preferred_cv_format": profile.preferred_cv_format,
        "resume_name": profile.resume_name,
        "skills": list(profile.skills or []),
        "experience": list(profile.experience or []),
        "education": list(profile.education or []),
    }


def _has_scoring_profile(profile: dict[str, Any]) -> bool:
    skills = profile.get("skills")
    field = str(profile.get("field") or "").strip()
    return bool(skills) or bool(field)


def _job_to_out(model: JobModel, profile: dict[str, Any]) -> JobOut:
    match_score = model.match_score
    tier: str | None = None

    if _has_scoring_profile(profile):
        job_dict: dict[str, Any] = {
            "id": model.id,
            "title": model.title,
            "company": model.company,
            "level": model.level,
            "type": model.type,
            "location": model.location,
            "region_tag": model.region_tag,
            "global_perk": model.global_perk,
            "country_format": model.country_format,
            "salary": model.salary,
            "source": model.source,
            "source_url": model.source_url,
            "description": model.description,
            "skills": list(model.skills or []),
            "match_reason": model.match_reason,
            "is_hidden_job": model.is_hidden_job,
            "is_featured": model.is_featured,
            "is_saved": model.is_saved,
            "total_questions": model.total_questions,
        }
        result = score_job(profile, job_dict)
        match_score = result.match_percent
        tier = result.tier

    return JobOut(
        id=model.id,
        title=model.title,
        company=model.company,
        level=model.level,
        type=model.type,
        location=model.location,
        region_tag=model.region_tag,
        global_perk=model.global_perk,
        country_format=model.country_format,
        salary=model.salary,
        source=model.source,
        source_url=model.source_url,
        match_reason=model.match_reason,
        match_score=match_score,
        is_hidden_job=model.is_hidden_job,
        is_featured=model.is_featured,
        is_saved=model.is_saved,
        total_questions=model.total_questions,
        skills=list(model.skills or []),
        tier=tier,
    )


@router.get("", response_model=JobListResponse, response_model_by_alias=True)
def list_jobs(
    region: str | None = Query(default=None),
    perk: str | None = Query(default=None),
    country_format: str | None = Query(default=None),
    q: str | None = Query(default=None),
    min_score: int | None = Query(default=None, ge=0, le=100),
    hidden_only: bool = Query(default=False),
    offset: int = Query(default=0, ge=0),
    limit: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> JobListResponse:
    stmt = select(JobModel)

    if region:
        region_norm = region.strip().lower()
        if region_norm and region_norm != "all":
            stmt = stmt.where(func.lower(JobModel.region_tag) == region_norm)

    if perk:
        perk_norm = perk.strip().lower()
        if perk_norm and perk_norm != "all":
            stmt = stmt.where(func.lower(JobModel.global_perk) == perk_norm)

    if country_format:
        format_norm = country_format.strip().lower()
        if format_norm and format_norm != "all":
            stmt = stmt.where(func.lower(JobModel.country_format) == format_norm)

    if hidden_only:
        stmt = stmt.where(JobModel.is_hidden_job.is_(True))

    if q and q.strip():
        pattern = f"%{_escape_like(q.strip().lower())}%"
        stmt = stmt.where(
            or_(
                func.lower(JobModel.title).like(pattern, escape="\\"),
                func.lower(JobModel.company).like(pattern, escape="\\"),
                func.lower(JobModel.location).like(pattern, escape="\\"),
                func.lower(JobModel.description).like(pattern, escape="\\"),
            )
        )

    stmt = stmt.order_by(JobModel.updated_at.desc())
    rows = list(db.scalars(stmt).all())
    profile = _profile_dict(db)

    scored_items = [_job_to_out(row, profile) for row in rows]
    if min_score is not None:
        scored_items = [item for item in scored_items if item.match_score >= min_score]

    # Rows arrive ordered by updated_at desc; Timsort stability preserves that tie-breaker.
    scored_items.sort(key=lambda item: item.match_score, reverse=True)

    total = len(scored_items)
    page = scored_items[offset : offset + limit]
    return JobListResponse(items=page, total=total, offset=offset, limit=limit)


@router.get("/{job_id}", response_model=JobOut, response_model_by_alias=True)
def get_job(job_id: str, db: Session = Depends(get_db)) -> JobOut:
    clean_id = (job_id or "").strip()
    if not clean_id or len(clean_id) > 64:
        raise HTTPException(status_code=404, detail="Job not found.")
    model = db.get(JobModel, clean_id)
    if model is None:
        raise HTTPException(status_code=404, detail="Job not found.")
    return _job_to_out(model, _profile_dict(db))


@router.post("/sync", response_model=JobSyncResponse, response_model_by_alias=True)
async def sync_jobs(
    payload: JobSyncRequest | None = Body(default=None),
    db: Session = Depends(get_db),
) -> JobSyncResponse:
    req = payload or JobSyncRequest()
    result = await sync_all_jobs(
        db,
        sources=req.sources,
        max_per_source=req.max_per_source,
        use_seed_fallback=req.use_seed_fallback,
    )
    return JobSyncResponse(**result)
