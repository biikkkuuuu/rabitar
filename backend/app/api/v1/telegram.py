from __future__ import annotations

from datetime import datetime, timezone
import hmac
import logging

from fastapi import APIRouter, Depends, HTTPException, Request
import httpx
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.sanitizer import sanitize_job_text
from app.db.database import get_db
from app.db.models import ApplicationModel, JobModel, TelegramUserModel
from app.schemas.schemas import TelegramWebhookResponse

router = APIRouter(prefix="/telegram", tags=["telegram"])
logger = logging.getLogger(__name__)

_HELP_TEXT = (
    "Rabitar Bot commands:\n"
    "/start - Subscribe to job & application alerts\n"
    "/jobs - Show top 5 matched roles\n"
    "/status - Show application counts by stage\n"
    "/help - Show this command list"
)


def _build_jobs_reply(db: Session) -> str:
    jobs = list(
        db.scalars(
            select(JobModel)
            .order_by(JobModel.match_score.desc(), JobModel.updated_at.desc())
            .limit(5)
        ).all()
    )
    if not jobs:
        return "No jobs are synced yet. Run a job sync in Rabitar first, then try /jobs."
    lines = ["Top Rabitar matches:"]
    for job in jobs:
        perk = job.global_perk or "General"
        lines.append(
            f"- {job.title} · {job.company} · {job.region_tag}/{perk} · {job.salary}"
        )
    return "\n".join(lines)


def _build_status_reply(db: Session) -> str:
    rows = db.execute(
        select(ApplicationModel.stage, func.count())
        .group_by(ApplicationModel.stage)
        .order_by(ApplicationModel.stage.asc())
    ).all()
    if not rows:
        return "No applications tracked yet. Review a role in Rabitar to get started."
    total = sum(int(count) for _, count in rows)
    lines = [f"Application status ({total} total):"]
    for stage, count in rows:
        lines.append(f"- {stage}: {int(count)}")
    return "\n".join(lines)


@router.post(
    "/webhook",
    response_model=TelegramWebhookResponse,
    response_model_by_alias=True,
)
async def telegram_webhook(
    request: Request,
    db: Session = Depends(get_db),
) -> TelegramWebhookResponse:
    expected_secret = settings.telegram_webhook_secret
    if expected_secret:
        provided_secret = request.headers.get("X-Telegram-Bot-Api-Secret-Token", "")
        if not hmac.compare_digest(
            provided_secret.encode("utf-8"),
            expected_secret.encode("utf-8"),
        ):
            raise HTTPException(
                status_code=403,
                detail="Invalid Telegram webhook secret token.",
            )

    try:
        update = await request.json()
    except ValueError:
        raise HTTPException(status_code=400, detail="Invalid JSON payload.") from None

    if not isinstance(update, dict):
        return TelegramWebhookResponse(ok=True, handled=False)

    message = update.get("message") or update.get("edited_message")
    if not isinstance(message, dict):
        return TelegramWebhookResponse(ok=True, handled=False)

    chat = message.get("chat")
    chat_id = chat.get("id") if isinstance(chat, dict) else None
    text = message.get("text")
    if chat_id is None or not isinstance(text, str) or not text.strip():
        return TelegramWebhookResponse(ok=True, handled=False)

    chat_id_str = str(chat_id).strip()[:64]
    if not chat_id_str:
        return TelegramWebhookResponse(ok=True, handled=False)

    sender = message.get("from") if isinstance(message.get("from"), dict) else {}
    raw_username = sender.get("username")
    raw_first_name = sender.get("first_name")
    username = (
        sanitize_job_text(raw_username, max_length=120) or None
        if isinstance(raw_username, str)
        else None
    )
    first_name = (
        sanitize_job_text(raw_first_name, max_length=160) or None
        if isinstance(raw_first_name, str)
        else None
    )

    cleaned_text = text.strip()
    first_token = cleaned_text.split()[0]
    command = (
        first_token.split("@", 1)[0].lower() if first_token.startswith("/") else ""
    )
    last_command = (command or cleaned_text)[:120]

    user = db.scalars(
        select(TelegramUserModel)
        .where(TelegramUserModel.chat_id == chat_id_str)
        .limit(1)
    ).first()
    now = datetime.now(timezone.utc)
    if user is None:
        user = TelegramUserModel(
            chat_id=chat_id_str,
            username=username,
            first_name=first_name,
            is_active=True,
            last_command=last_command,
            created_at=now,
            updated_at=now,
        )
        db.add(user)
    else:
        user.username = username
        user.first_name = first_name
        user.is_active = True
        user.last_command = last_command
        user.updated_at = now
    db.commit()

    if command == "/start":
        greeting = f"Hi {first_name}! " if first_name else "Welcome! "
        reply_text = (
            f"{greeting}Rabitar alerts are active for this chat.\n\n{_HELP_TEXT}"
        )
    elif command == "/jobs":
        reply_text = _build_jobs_reply(db)
    elif command == "/status":
        reply_text = _build_status_reply(db)
    elif command == "/help":
        reply_text = _HELP_TEXT
    else:
        reply_text = "Try /jobs for top matches, /status for application progress, or /help."

    delivered = False
    bot_token = settings.telegram_bot_token.strip()
    if bot_token:
        try:
            async with httpx.AsyncClient(timeout=10.0) as client:
                response = await client.post(
                    f"https://api.telegram.org/bot{bot_token}/sendMessage",
                    json={"chat_id": chat_id, "text": reply_text},
                )
            delivered = 200 <= response.status_code < 300
        except Exception as exc:
            logger.warning("Telegram sendMessage failed (%s).", type(exc).__name__)
            delivered = False

    return TelegramWebhookResponse(
        ok=True,
        handled=True,
        command=command or "text",
        reply_text=reply_text,
        delivered=delivered,
    )
