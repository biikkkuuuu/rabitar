from __future__ import annotations

from typing import Any

from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.db.database import get_db
from app.db.models import JobModel, UserProfileModel
from app.schemas.schemas import (
    AiChatRequest,
    AiChatResponse,
    CriticStageReportOut,
    CvCriticRequest,
    CvCriticResponse,
    UserProfilePayload,
)
from app.services.ai_router import generate_chat_reply
from app.services.cv_critic import CriticStageReport, critique_cv

router = APIRouter(prefix="/ai", tags=["ai"])


def load_profile_dict(
    db: Session,
    payload_profile: UserProfilePayload | None = None,
) -> dict[str, Any]:
    if payload_profile is not None:
        return payload_profile.model_dump()
    model = db.get(UserProfileModel, "default")
    if model is None:
        return {}
    return {
        "name": model.name,
        "role": model.role,
        "phone": model.phone,
        "location": model.location,
        "email": model.email,
        "work_type": model.work_type,
        "field": model.field,
        "preferred_location": model.preferred_location,
        "stage": model.stage,
        "preferred_cv_format": model.preferred_cv_format,
        "resume_name": model.resume_name,
        "skills": list(model.skills or []),
        "experience": list(model.experience or []),
        "education": list(model.education or []),
    }


def _job_model_to_dict(model: JobModel) -> dict[str, Any]:
    return {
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


def _to_stage_out(report: CriticStageReport) -> CriticStageReportOut:
    return CriticStageReportOut(
        agent_name=report.agent_name,
        score=report.score,
        summary=report.summary,
        issues=list(report.issues),
        suggestions=list(report.suggestions),
    )


@router.post("/chat", response_model=AiChatResponse, response_model_by_alias=True)
async def ai_chat(
    payload: AiChatRequest,
    db: Session = Depends(get_db),
) -> AiChatResponse:
    profile = load_profile_dict(db, payload.profile)
    top_jobs = list(
        db.scalars(
            select(JobModel)
            .order_by(JobModel.match_score.desc(), JobModel.updated_at.desc())
            .limit(15)
        ).all()
    )
    job_dicts = [_job_model_to_dict(job) for job in top_jobs]
    history = [{"text": turn.text, "is_user": turn.is_user} for turn in payload.history]

    result = await generate_chat_reply(
        payload.prompt,
        profile,
        job_dicts,
        history=history,
        prefer_local=payload.prefer_local,
        allow_paid_fallback=bool(
            payload.allow_paid_fallback and settings.allow_paid_fallback
        ),
    )
    return AiChatResponse(
        reply=result.reply,
        provider_used=result.provider_used.value,
        used_fallback=result.used_fallback,
        attempts=[tier.value for tier in result.attempts],
        reason=result.reason,
    )


@router.post("/cv-critic", response_model=CvCriticResponse, response_model_by_alias=True)
async def cv_critic(
    payload: CvCriticRequest,
    db: Session = Depends(get_db),
) -> CvCriticResponse:
    profile = load_profile_dict(db, payload.profile)

    job_dict: dict[str, Any] = {}
    if payload.job is not None:
        job_dict = payload.job.model_dump()
    elif payload.job_id is not None and payload.job_id.strip():
        clean_id = payload.job_id.strip()
        if len(clean_id) > 64:
            raise HTTPException(status_code=404, detail="Job not found.")
        job_model = db.get(JobModel, clean_id)
        if job_model is None:
            raise HTTPException(status_code=404, detail="Job not found.")
        job_dict = _job_model_to_dict(job_model)

    report = await critique_cv(
        profile,
        job_dict,
        bullets=payload.bullets,
        country_format=payload.country_format,
        use_ai_polish=payload.use_ai_polish,
    )
    return CvCriticResponse(
        overall_score=report.overall_score,
        verdict=report.verdict,
        ats_report=_to_stage_out(report.ats_report),
        role_fit_report=_to_stage_out(report.role_fit_report),
        bullet_impact_report=_to_stage_out(report.bullet_impact_report),
        action_items=list(report.action_items),
        sanitized_job_context=report.sanitized_job_context,
        ai_note=report.ai_note,
    )
