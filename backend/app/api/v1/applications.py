from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.sanitizer import sanitize_job_text
from app.db.database import get_db
from app.db.models import ApplicationModel
from app.schemas.schemas import (
    ApplicationCreateRequest,
    ApplicationOut,
    ApplicationUpdateRequest,
)

router = APIRouter(prefix="/applications", tags=["applications"])

_APPROVAL_ERROR_DETAIL = "Explicit user approval is required before submission."


def _today_label() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d")


def _app_to_out(model: ApplicationModel) -> ApplicationOut:
    return ApplicationOut(
        id=model.id,
        job_id=model.job_id,
        job_title=model.job_title,
        company=model.company,
        stage=model.stage,
        date=model.date,
        filled_count=model.filled_count,
        total_questions=model.total_questions,
        cv_version_tag=model.cv_version_tag,
        approved=model.approved,
    )


@router.get("", response_model=list[ApplicationOut], response_model_by_alias=True)
def list_applications(db: Session = Depends(get_db)) -> list[ApplicationOut]:
    rows = list(
        db.scalars(
            select(ApplicationModel).order_by(ApplicationModel.created_at.desc())
        ).all()
    )
    return [_app_to_out(row) for row in rows]


@router.post(
    "",
    response_model=ApplicationOut,
    status_code=201,
    response_model_by_alias=True,
)
def create_application(
    payload: ApplicationCreateRequest,
    db: Session = Depends(get_db),
) -> ApplicationOut:
    stage = sanitize_job_text(payload.stage, max_length=48) or "Filling"
    if stage.strip().lower() == "applied" and not payload.approved:
        raise HTTPException(status_code=400, detail=_APPROVAL_ERROR_DETAIL)

    clean_title = sanitize_job_text(payload.job_title, max_length=240)
    clean_company = sanitize_job_text(payload.company, max_length=240)
    if not clean_title or not clean_company:
        raise HTTPException(
            status_code=400,
            detail="Both jobTitle and company are required.",
        )

    clean_job_id = (payload.job_id or "").strip() or None
    if clean_job_id is not None and len(clean_job_id) > 64:
        raise HTTPException(status_code=400, detail="Invalid jobId.")

    total_questions = max(1, int(payload.total_questions))
    clamped_filled = max(0, min(int(payload.filled_count), total_questions))
    cv_tag = sanitize_job_text(payload.cv_version_tag, max_length=120) or "v1.0 · Master"

    existing: ApplicationModel | None = None
    if clean_job_id is not None:
        existing = db.scalars(
            select(ApplicationModel)
            .where(ApplicationModel.job_id == clean_job_id)
            .limit(1)
        ).first()

    if existing is not None:
        existing.job_title = clean_title
        existing.company = clean_company
        existing.stage = stage
        existing.total_questions = total_questions
        existing.filled_count = clamped_filled
        existing.cv_version_tag = cv_tag
        existing.approved = bool(existing.approved or payload.approved)
        if not existing.date:
            existing.date = _today_label()
        model = existing
    else:
        model = ApplicationModel(
            job_id=clean_job_id,
            job_title=clean_title,
            company=clean_company,
            stage=stage,
            date=_today_label(),
            filled_count=clamped_filled,
            total_questions=total_questions,
            cv_version_tag=cv_tag,
            approved=bool(payload.approved),
        )
        db.add(model)

    db.commit()
    db.refresh(model)
    return _app_to_out(model)


@router.patch(
    "/{app_id}",
    response_model=ApplicationOut,
    response_model_by_alias=True,
)
def update_application(
    app_id: str,
    payload: ApplicationUpdateRequest,
    db: Session = Depends(get_db),
) -> ApplicationOut:
    clean_id = (app_id or "").strip()
    if not clean_id or len(clean_id) > 64:
        raise HTTPException(status_code=404, detail="Application not found.")

    model = db.get(ApplicationModel, clean_id)
    if model is None:
        raise HTTPException(status_code=404, detail="Application not found.")

    next_stage = (
        sanitize_job_text(payload.stage, max_length=48) or model.stage
        if payload.stage is not None
        else model.stage
    )
    effective_approved = (
        bool(payload.approved) if payload.approved is not None else bool(model.approved)
    )

    if next_stage.strip().lower() == "applied" and not effective_approved:
        raise HTTPException(status_code=400, detail=_APPROVAL_ERROR_DETAIL)

    model.stage = next_stage
    if payload.approved is not None:
        model.approved = bool(payload.approved)
    if payload.cv_version_tag is not None:
        model.cv_version_tag = (
            sanitize_job_text(payload.cv_version_tag, max_length=120)
            or model.cv_version_tag
        )
    if payload.filled_count is not None:
        model.filled_count = max(
            0, min(int(payload.filled_count), max(1, model.total_questions))
        )

    db.commit()
    db.refresh(model)
    return _app_to_out(model)
