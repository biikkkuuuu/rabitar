from __future__ import annotations

from functools import lru_cache
from urllib.parse import urlsplit, urlunsplit

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


def _split_csv(value: str) -> list[str]:
    return [item.strip() for item in value.split(",") if item.strip()]


def _redact_database_url(url: str) -> str:
    try:
        parts = urlsplit(url)
        if parts.password is None:
            return url
        netloc = parts.netloc
        if "@" in netloc:
            userinfo, host = netloc.rsplit("@", 1)
            username = userinfo.split(":", 1)[0]
            netloc = f"{username}:***@{host}"
        return urlunsplit((parts.scheme, netloc, parts.path, parts.query, parts.fragment))
    except ValueError:
        return "<redacted>"


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    app_env: str = "development"
    database_url: str = "sqlite:///./rabitar.db"
    cors_origins: str = "http://localhost:3000,http://localhost:5173,http://127.0.0.1:3000"

    gemini_api_key: str = Field(default="", repr=False)
    gemini_model: str = "gemini-2.5-flash"
    paid_fallback_api_key: str = Field(default="", repr=False)
    allow_paid_fallback: bool = False

    scraper_timeout_seconds: float = Field(default=12.0, gt=0.0, le=120.0)
    scraper_max_per_source: int = Field(default=25, ge=1, le=200)
    greenhouse_boards: str = "canonical,gitlab,elastic"
    lever_sites: str = ""

    upload_dir: str = "./uploads"
    max_upload_bytes: int = Field(default=5_242_880, ge=1024, le=52_428_800)

    telegram_bot_token: str = Field(default="", repr=False)
    telegram_webhook_secret: str = Field(default="", repr=False)

    auto_seed_on_empty: bool = True

    def cors_origins_list(self) -> list[str]:
        return _split_csv(self.cors_origins)

    def greenhouse_boards_list(self) -> list[str]:
        return _split_csv(self.greenhouse_boards)

    def lever_sites_list(self) -> list[str]:
        return _split_csv(self.lever_sites)

    def normalized_database_url(self) -> str:
        raw = self.database_url.strip()
        if raw.lower().startswith("postgres://"):
            return "postgresql://" + raw[len("postgres://") :]
        return raw

    def __repr__(self) -> str:
        return (
            "Settings("
            f"app_env={self.app_env!r}, "
            f"database_url={_redact_database_url(self.normalized_database_url())!r}, "
            f"gemini_model={self.gemini_model!r}, "
            f"gemini_configured={bool(self.gemini_api_key)}, "
            f"allow_paid_fallback={self.allow_paid_fallback!r}, "
            f"telegram_configured={bool(self.telegram_bot_token)}, "
            f"auto_seed_on_empty={self.auto_seed_on_empty!r}"
            ")"
        )


@lru_cache
def get_settings() -> Settings:
    return Settings()


settings = get_settings()
