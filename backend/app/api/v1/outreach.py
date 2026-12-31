from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from app.api.v1.ai import load_profile_dict
from app.db.database import get_db
from app.db.models import JobModel, ReferralDraftModel
from app.schemas.schemas import OutreachDraftOut, OutreachGenerateRequest
from app.services.outreach import generate_outreach_drafts

router = APIRouter(prefix="/outreach", tags=["outreach"])


@router.post(
    "/generate",
    response_model=OutreachDraftOut,
    response_model_by_alias=True,
)
async def generate_outreach(
    payload: OutreachGenerateRequest,
    db: Session = Depends(get_db),
) -> OutreachDraftOut:
    profile = load_profile_dict(db, payload.profile)

    job_model: JobModel | None = None
    if payload.job_id is not None and payload.job_id.strip():
        clean_id = payload.job_id.strip()
        if len(clean_id) > 64:
            raise HTTPException(status_code=404, detail="Job not found.")
        job_model = db.get(JobModel, clean_id)
        if job_model is None:
            raise HTTPException(status_code=404, detail="Job not found.")

    company = (
        payload.company
        or (job_model.company if job_model is not None else None)
        or "the company"
    )
    role = (
        payload.role
        or (job_model.title if job_model is not None else None)
        or str(profile.get("role") or "Software Engineer")
    )
    country_format = (
        payload.country_format
        or (job_model.country_format if job_model is not None else None)
        or str(profile.get("preferred_cv_format") or "India")
    )
    global_perk = payload.global_perk or (
        job_model.global_perk if job_model is not None else ""
    )

    draft = await generate_outreach_drafts(
        company=company,
        role=role,
        profile=profile,
        country_format=country_format,
        global_perk=global_perk,
        recipient_hint=payload.recipient_hint,
        use_ai_polish=payload.use_ai_polish,
    )

    row = ReferralDraftModel(
        id=draft["id"],
        company=draft["company"],
        role=draft["role"],
        recipient_hint=draft["recipient_hint"],
        messages_by_persona=dict(draft["messages_by_persona"]),
        is_sent=False,
    )
    db.add(row)
    db.commit()
    db.refresh(row)

    return OutreachDraftOut(
        id=row.id,
        company=row.company,
        role=row.role,
        recipient_hint=row.recipient_hint,
        messages_by_persona=dict(row.messages_by_persona or {}),
        is_sent=row.is_sent,
        provider_used=draft["provider_used"],
    )
