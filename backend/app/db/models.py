from __future__ import annotations

from datetime import datetime, timezone
from uuid import uuid4

from sqlalchemy import JSON, Boolean, DateTime, ForeignKey, Integer, String, Text
from sqlalchemy.orm import Mapped, mapped_column

from app.db.database import Base


def _utcnow() -> datetime:
    return datetime.now(timezone.utc)


def _new_id() -> str:
    return uuid4().hex


class JobModel(Base):
    __tablename__ = "jobs"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_new_id)
    external_id: Mapped[str] = mapped_column(
        String(128), unique=True, index=True, nullable=False
    )
    title: Mapped[str] = mapped_column(String(240), nullable=False)
    company: Mapped[str] = mapped_column(String(240), nullable=False)
    level: Mapped[str] = mapped_column(String(80), nullable=False, default="Fresher")
    type: Mapped[str] = mapped_column(String(80), nullable=False, default="Full-time")
    location: Mapped[str] = mapped_column(String(200), nullable=False, default="Remote")
    region_tag: Mapped[str] = mapped_column(
        String(32), index=True, nullable=False, default="Global"
    )
    global_perk: Mapped[str] = mapped_column(String(64), nullable=False, default="")
    country_format: Mapped[str] = mapped_column(
        String(32), index=True, nullable=False, default="India"
    )
    salary: Mapped[str] = mapped_column(
        String(120), nullable=False, default="Not disclosed"
    )
    source: Mapped[str] = mapped_column(
        String(80), index=True, nullable=False, default="Remotive"
    )
    source_url: Mapped[str] = mapped_column(String(500), nullable=False, default="")
    description: Mapped[str] = mapped_column(Text, nullable=False, default="")
    skills: Mapped[list[str]] = mapped_column(JSON, nullable=False, default=list)
    match_reason: Mapped[str] = mapped_column(Text, nullable=False, default="")
    match_score: Mapped[int] = mapped_column(Integer, nullable=False, default=75)
    is_hidden_job: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    is_featured: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    is_saved: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    total_questions: Mapped[int] = mapped_column(Integer, nullable=False, default=6)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow, onupdate=_utcnow
    )


class ApplicationModel(Base):
    __tablename__ = "applications"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_new_id)
    job_id: Mapped[str | None] = mapped_column(
        String(64),
        ForeignKey("jobs.id", ondelete="SET NULL"),
        index=True,
        nullable=True,
    )
    job_title: Mapped[str] = mapped_column(String(240), nullable=False)
    company: Mapped[str] = mapped_column(String(240), nullable=False)
    stage: Mapped[str] = mapped_column(
        String(48), index=True, nullable=False, default="Filling"
    )
    date: Mapped[str] = mapped_column(String(64), nullable=False, default="")
    filled_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    total_questions: Mapped[int] = mapped_column(Integer, nullable=False, default=7)
    cv_version_tag: Mapped[str] = mapped_column(
        String(120), nullable=False, default="v1.0 · Master"
    )
    approved: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow, onupdate=_utcnow
    )


class UserProfileModel(Base):
    __tablename__ = "user_profiles"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default="default")
    name: Mapped[str] = mapped_column(String(160), nullable=False, default="")
    role: Mapped[str] = mapped_column(
        String(160), nullable=False, default="Android Developer"
    )
    phone: Mapped[str] = mapped_column(String(64), nullable=False, default="")
    location: Mapped[str] = mapped_column(String(160), nullable=False, default="")
    email: Mapped[str] = mapped_column(String(240), nullable=False, default="")
    work_type: Mapped[str] = mapped_column(String(64), nullable=False, default="")
    field: Mapped[str] = mapped_column(String(120), nullable=False, default="")
    preferred_location: Mapped[str] = mapped_column(
        String(160), nullable=False, default=""
    )
    stage: Mapped[str] = mapped_column(String(80), nullable=False, default="")
    preferred_cv_format: Mapped[str] = mapped_column(
        String(32), nullable=False, default="India"
    )
    resume_name: Mapped[str] = mapped_column(
        String(240), nullable=False, default="fresher_master_cv.pdf"
    )
    skills: Mapped[list[str]] = mapped_column(JSON, nullable=False, default=list)
    experience: Mapped[list[str]] = mapped_column(JSON, nullable=False, default=list)
    education: Mapped[list[str]] = mapped_column(JSON, nullable=False, default=list)
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow, onupdate=_utcnow
    )


class ResumeVersionModel(Base):
    __tablename__ = "resume_versions"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_new_id)
    version_tag: Mapped[str] = mapped_column(String(120), nullable=False)
    target_role: Mapped[str] = mapped_column(String(200), nullable=False, default="")
    company: Mapped[str] = mapped_column(String(200), nullable=False, default="")
    country_format: Mapped[str] = mapped_column(
        String(32), nullable=False, default="India"
    )
    original_filename: Mapped[str] = mapped_column(
        String(240), nullable=False, default=""
    )
    stored_path: Mapped[str] = mapped_column(String(500), nullable=False, default="")
    detected_format: Mapped[str] = mapped_column(
        String(32), nullable=False, default="pdf"
    )
    extracted_skills: Mapped[list[str]] = mapped_column(
        JSON, nullable=False, default=list
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow
    )


class ReferralDraftModel(Base):
    __tablename__ = "referral_drafts"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_new_id)
    company: Mapped[str] = mapped_column(String(200), nullable=False)
    role: Mapped[str] = mapped_column(String(200), nullable=False)
    recipient_hint: Mapped[str] = mapped_column(String(240), nullable=False, default="")
    messages_by_persona: Mapped[dict[str, str]] = mapped_column(
        JSON, nullable=False, default=dict
    )
    is_sent: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow
    )


class TelegramUserModel(Base):
    __tablename__ = "telegram_users"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_new_id)
    chat_id: Mapped[str] = mapped_column(
        String(64), unique=True, index=True, nullable=False
    )
    username: Mapped[str | None] = mapped_column(String(120), nullable=True)
    first_name: Mapped[str | None] = mapped_column(String(160), nullable=True)
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    last_command: Mapped[str] = mapped_column(String(120), nullable=False, default="")
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=_utcnow, onupdate=_utcnow
    )
