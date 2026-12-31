from __future__ import annotations

from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI
from fastapi.middleware.cors import CORSMiddleware
from sqlalchemy import func, select, text
from sqlalchemy.orm import Session

from app.api.v1 import ai, applications, jobs, outreach, profile, telegram
from app.core.config import settings
from app.db.database import SessionLocal, get_db, init_db
from app.db.models import JobModel
from app.schemas.schemas import HealthResponse
from app.services.scrapers import seed_jobs_if_empty

APP_VERSION = "0.1.0"


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    init_db()
    if settings.auto_seed_on_empty:
        with SessionLocal() as db:
            seed_jobs_if_empty(db)
    yield


app = FastAPI(title="Rabitar API", version=APP_VERSION, lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins_list(),
    allow_credentials=True,
    allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
    allow_headers=["*"],
)


@app.get("/health", response_model=HealthResponse, response_model_by_alias=True)
def health_check(db: Session = Depends(get_db)) -> HealthResponse:
    db.execute(text("SELECT 1"))
    jobs_count = db.scalar(select(func.count()).select_from(JobModel)) or 0
    return HealthResponse(
        status="ok",
        database="ok",
        jobs_count=int(jobs_count),
        gemini_configured=bool(settings.gemini_api_key.strip()),
        telegram_configured=bool(settings.telegram_bot_token.strip()),
        version=APP_VERSION,
    )


app.include_router(jobs.router, prefix="/api/v1")
app.include_router(profile.router, prefix="/api/v1")
app.include_router(ai.router, prefix="/api/v1")
app.include_router(applications.router, prefix="/api/v1")
app.include_router(outreach.router, prefix="/api/v1")
app.include_router(telegram.router, prefix="/api/v1")
