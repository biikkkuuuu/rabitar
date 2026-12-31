from __future__ import annotations

from collections.abc import Generator
from typing import Any

from sqlalchemy import Engine, create_engine
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker

from app.core.config import settings


class Base(DeclarativeBase):
    """SQLAlchemy 2.0 declarative base for all Rabitar ORM models."""


def _normalize_url(database_url: str) -> str:
    raw = database_url.strip()
    if raw.lower().startswith("postgres://"):
        return "postgresql://" + raw[len("postgres://") :]
    return raw


def create_db_engine(database_url: str | None = None) -> Engine:
    """Create a SQLAlchemy engine configured for SQLite or PostgreSQL/MySQL."""
    url = _normalize_url(database_url) if database_url else settings.normalized_database_url()
    is_sqlite = url.lower().startswith("sqlite")
    kwargs: dict[str, Any] = {"future": True}
    if is_sqlite:
        kwargs["connect_args"] = {"check_same_thread": False}
    else:
        kwargs["pool_pre_ping"] = True
    return create_engine(url, **kwargs)


engine: Engine = create_db_engine()
SessionLocal = sessionmaker(
    bind=engine,
    autoflush=False,
    autocommit=False,
    expire_on_commit=False,
)


def get_db() -> Generator[Session, None, None]:
    """Yield a database session and close it reliably when the request finishes."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


def init_db(target_engine: Engine | None = None) -> None:
    """Import ORM models and create any missing tables on the target engine."""
    import app.db.models  # noqa: F401

    Base.metadata.create_all(bind=target_engine or engine)
