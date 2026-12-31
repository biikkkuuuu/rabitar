from __future__ import annotations

from datetime import datetime
from enum import Enum

from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel


class CamelModel(BaseModel):
    """Base schema emitting camelCase aliases while accepting snake_case input."""

    model_config = ConfigDict(
        alias_generator=to_camel,
        populate_by_name=True,
        from_attributes=True,
    )


class OutreachPersonaEnum(str, Enum):
    Recruiter = "Recruiter"
    HR = "HR"
    HiringManager = "HiringManager"
    Referral = "Referral"


class JobOut(CamelModel):
    id: str
    title: str
    company: str
    level: str
    type: str
    location: str
    region_tag: str = "India"
    global_perk: str = ""
    country_format: str = "India"
    salary: str = "Not disclosed"
    source: str = "Remotive"
    source_url: str = ""
    match_reason: str = ""
    match_score: int = 75
    is_hidden_job: bool = False
    is_featured: bool = False
    is_saved: bool = False
    total_questions: int = 6
    skills: list[str] = Field(default_factory=list)
    tier: str | None = None


class JobListResponse(CamelModel):
    items: list[JobOut]
    total: int
    offset: int
    limit: int


class JobSyncRequest(CamelModel):
    sources: list[str] | None = None
    max_per_source: int = Field(default=25, ge=1, le=100)
    use_seed_fallback: bool = True


class JobSyncResponse(CamelModel):
    inserted: int
    updated: int
    skipped: int
    total_jobs: int
    source_counts: dict[str, int] = Field(default_factory=dict)
    errors: list[str] = Field(default_factory=list)


class UserProfilePayload(CamelModel):
    name: str = ""
    role: str = "Android Developer"
    phone: str = ""
    location: str = ""
    email: str = ""
    work_type: str = ""
    field: str = ""
    preferred_location: str = ""
    stage: str = ""
    preferred_cv_format: str = "India"
    resume_name: str = "fresher_master_cv.pdf"
    skills: list[str] = Field(
        default_factory=lambda: ["kotlin", "python", "java", "html", "css"]
    )
    experience: list[str] = Field(default_factory=list)
    education: list[str] = Field(default_factory=list)


class ApplicationOut(CamelModel):
    id: str
    job_id: str | None = None
    job_title: str
    company: str
    stage: str = "Filling"
    date: str = ""
    filled_count: int = 0
    total_questions: int = 7
    cv_version_tag: str = "v1.0 · Master"
    approved: bool = False


class ApplicationCreateRequest(CamelModel):
    job_id: str | None = None
    job_title: str = Field(min_length=1, max_length=240)
    company: str = Field(min_length=1, max_length=240)
    stage: str = "Filling"
    filled_count: int = Field(default=0, ge=0)
    total_questions: int = Field(default=7, ge=1)
    cv_version_tag: str = "v1.0 · Master"
    approved: bool = False


class ApplicationUpdateRequest(CamelModel):
    stage: str | None = None
    filled_count: int | None = Field(default=None, ge=0)
    cv_version_tag: str | None = None
    approved: bool | None = None


class ChatTurn(CamelModel):
    text: str
    is_user: bool


class AiChatRequest(CamelModel):
    prompt: str = Field(min_length=1, max_length=2000)
    history: list[ChatTurn] = Field(default_factory=list)
    profile: UserProfilePayload | None = None
    prefer_local: bool = False
    allow_paid_fallback: bool = False


class AiChatResponse(CamelModel):
    reply: str
    provider_used: str
    used_fallback: bool
    attempts: list[str] = Field(default_factory=list)
    reason: str = ""


class RubricBreakdownOut(CamelModel):
    skills: int
    role_fit: int
    location_work_type: int
    stage_experience: int
    perks_compensation: int


class CriticStageReportOut(CamelModel):
    agent_name: str
    score: int
    summary: str
    issues: list[str] = Field(default_factory=list)
    suggestions: list[str] = Field(default_factory=list)


class CvCriticRequest(CamelModel):
    profile: UserProfilePayload | None = None
    job_id: str | None = None
    job: JobOut | None = None
    bullets: list[str] | None = None
    country_format: str | None = None
    use_ai_polish: bool = False


class CvCriticResponse(CamelModel):
    overall_score: int
    verdict: str
    ats_report: CriticStageReportOut
    role_fit_report: CriticStageReportOut
    bullet_impact_report: CriticStageReportOut
    action_items: list[str] = Field(default_factory=list)
    sanitized_job_context: str = ""
    ai_note: str | None = None


class OutreachGenerateRequest(CamelModel):
    job_id: str | None = None
    company: str | None = None
    role: str | None = None
    country_format: str | None = None
    global_perk: str = ""
    recipient_hint: str | None = None
    profile: UserProfilePayload | None = None
    use_ai_polish: bool = False


class OutreachDraftOut(CamelModel):
    id: str
    company: str
    role: str
    recipient_hint: str = ""
    messages_by_persona: dict[str, str] = Field(default_factory=dict)
    is_sent: bool = False
    provider_used: str = "LOCAL_RUBRIC"


class ResumeUploadResponse(CamelModel):
    id: str
    version_tag: str
    resume_name: str
    detected_format: str
    extracted_skills: list[str] = Field(default_factory=list)
    country_format: str
    created_at: datetime


class HealthResponse(CamelModel):
    status: str
    database: str
    jobs_count: int
    gemini_configured: bool
    telegram_configured: bool
    version: str


class TelegramWebhookResponse(CamelModel):
    ok: bool
    handled: bool
    command: str | None = None
    reply_text: str | None = None
    delivered: bool = False
