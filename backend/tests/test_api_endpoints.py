from __future__ import annotations

from pathlib import Path
import re
from typing import Any

from fastapi.testclient import TestClient
import httpx
import pytest
from sqlalchemy.orm import Session

from app.api.v1 import jobs as jobs_route
from app.core.config import settings
from app.services import scrapers
from app.services.scrapers import SEED_JOBS, upsert_jobs


def test_health_endpoint(
    client: TestClient,
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    response = client.get("/health")
    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "ok"
    assert body["database"] == "ok"
    assert body["jobsCount"] == 0
    assert body["geminiConfigured"] is False
    assert body["telegramConfigured"] is False

    fake_gemini = "FAKE_GEMINI_SECRET_987"
    fake_telegram = "FAKE_TELEGRAM_TOKEN_654"
    monkeypatch.setattr(settings, "gemini_api_key", fake_gemini)
    monkeypatch.setattr(settings, "telegram_bot_token", fake_telegram)

    configured_resp = client.get("/health")
    assert configured_resp.status_code == 200
    raw_text = configured_resp.text
    configured_body = configured_resp.json()
    assert configured_body["geminiConfigured"] is True
    assert configured_body["telegramConfigured"] is True
    assert fake_gemini not in raw_text
    assert fake_telegram not in raw_text


def test_jobs_list_filters_and_detail(
    client: TestClient,
    db_session: Session,
) -> None:
    upsert_jobs(db_session, list(SEED_JOBS))

    resp = client.get("/api/v1/jobs?limit=2&offset=0")
    assert resp.status_code == 200
    data = resp.json()
    assert data["total"] == len(SEED_JOBS)
    assert len(data["items"]) == 2
    assert data["limit"] == 2
    assert data["offset"] == 0

    first_item = data["items"][0]
    for camel_key in ("regionTag", "globalPerk", "countryFormat", "matchScore", "isHiddenJob"):
        assert camel_key in first_item

    india_resp = client.get("/api/v1/jobs?region=India")
    assert india_resp.status_code == 200
    india_items = india_resp.json()["items"]
    assert len(india_items) >= 1
    assert all(item["regionTag"] == "India" for item in india_items)

    visa_resp = client.get("/api/v1/jobs?perk=Visa%20Sponsored")
    assert visa_resp.status_code == 200
    visa_items = visa_resp.json()["items"]
    assert len(visa_items) >= 1
    assert all(item["globalPerk"] == "Visa Sponsored" for item in visa_items)

    search_resp = client.get("/api/v1/jobs?q=FastAPI")
    assert search_resp.status_code == 200
    search_items = search_resp.json()["items"]
    assert len(search_items) >= 1
    assert any("FastAPI" in item["title"] or "fastapi" in item["skills"] for item in search_items)

    detail_resp = client.get(f"/api/v1/jobs/{first_item['id']}")
    assert detail_resp.status_code == 200
    assert detail_resp.json()["id"] == first_item["id"]

    missing_resp = client.get("/api/v1/jobs/does-not-exist-id")
    assert missing_resp.status_code == 404


def test_jobs_sync_endpoint_mocked(
    client: TestClient,
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    monkeypatch.setattr(settings, "greenhouse_boards", "")
    monkeypatch.setattr(settings, "lever_sites", "")

    def handler(request: httpx.Request) -> httpx.Response:
        url = str(request.url)
        if "remotive.com" in url:
            return httpx.Response(
                200,
                json={
                    "jobs": [
                        {
                            "id": 501,
                            "title": "Android Kotlin Intern",
                            "company_name": "Mockify",
                            "candidate_required_location": "Remote, India",
                            "category": "Software Development",
                            "description": "Kotlin and Jetpack Compose internship.",
                            "salary": "₹18K / Mo",
                            "job_type": "internship",
                            "url": "https://remotive.com/jobs/501",
                            "tags": ["kotlin", "android"],
                        }
                    ]
                },
            )
        if "arbeitnow.com" in url:
            return httpx.Response(
                200,
                json={
                    "data": [
                        {
                            "slug": "eu-backend",
                            "title": "Python Engineer",
                            "company_name": "BerlinCloud",
                            "location": "Berlin, Germany",
                            "description": "FastAPI microservices.",
                            "remote": False,
                            "visa_sponsorship": True,
                            "job_types": ["Full-time"],
                            "url": "https://arbeitnow.com/jobs/eu-backend",
                            "tags": ["python", "fastapi"],
                        }
                    ]
                },
            )
        return httpx.Response(404)

    real_sync = scrapers.sync_all_jobs

    async def _mock_sync(
        db: Session,
        sources: list[str] | None = None,
        max_per_source: int = 25,
        use_seed_fallback: bool = True,
    ) -> dict[str, Any]:
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as mock_client:
            return await real_sync(
                db,
                sources=sources,
                max_per_source=max_per_source,
                use_seed_fallback=use_seed_fallback,
                client=mock_client,
            )

    monkeypatch.setattr(jobs_route, "sync_all_jobs", _mock_sync)

    resp = client.post(
        "/api/v1/jobs/sync",
        json={"sources": ["remotive", "arbeitnow"], "maxPerSource": 10},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["inserted"] == 2
    assert body["updated"] == 0
    assert body["totalJobs"] == 2
    assert body["sourceCounts"]["remotive"] == 1
    assert body["sourceCounts"]["arbeitnow"] == 1
    assert body["errors"] == []


def test_profile_get_put_roundtrip(client: TestClient) -> None:
    initial = client.get("/api/v1/profile")
    assert initial.status_code == 200
    defaults = initial.json()
    assert defaults["name"] == ""
    assert defaults["preferredCvFormat"] == "India"
    assert isinstance(defaults["skills"], list)

    payload = {
        "name": "Aarav Sharma",
        "role": "Backend Engineer",
        "phone": "+91 9876543210",
        "location": "Bengaluru, India",
        "email": "aarav@example.com",
        "workType": "Internship",
        "field": "Backend",
        "preferredLocation": "Remote, India",
        "stage": "Fresher",
        "preferredCvFormat": "EU",
        "resumeName": "aarav_cv.pdf",
        "skills": ["python", "fastapi", "postgresql"],
        "experience": ["Built FastAPI service cutting latency by 30% across 500 users."],
        "education": ["B.Tech CS, 2026"],
    }
    put_resp = client.put("/api/v1/profile", json=payload)
    assert put_resp.status_code == 200
    assert put_resp.json()["name"] == "Aarav Sharma"
    assert put_resp.json()["preferredCvFormat"] == "EU"

    after = client.get("/api/v1/profile")
    assert after.status_code == 200
    persisted = after.json()
    assert persisted["name"] == "Aarav Sharma"
    assert persisted["email"] == "aarav@example.com"
    assert persisted["skills"] == ["python", "fastapi", "postgresql"]
    assert persisted["preferredCvFormat"] == "EU"


def test_resume_upload_valid_txt_and_security_rejections(
    client: TestClient,
    tmp_path: Path,
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    upload_dir = tmp_path / "uploads"

    valid_resp = client.post(
        "/api/v1/resumes/upload",
        files={"file": ("../../evil.txt", b"Skills: Kotlin, Python, FastAPI", "text/plain")},
        data={"country_format": "India"},
    )
    assert valid_resp.status_code == 200
    body = valid_resp.json()
    assert "kotlin" in body["extractedSkills"]
    assert "python" in body["extractedSkills"]
    assert "fastapi" in body["extractedSkills"]
    assert body["resumeName"] == "evil.txt"
    assert body["detectedFormat"] == "txt"

    stored_files = list(upload_dir.iterdir())
    assert len(stored_files) == 1
    assert re.fullmatch(r"[0-9a-f]{32}\.txt", stored_files[0].name)
    assert not (tmp_path / "evil.txt").exists()

    exe_resp = client.post(
        "/api/v1/resumes/upload",
        files={"file": ("malware.exe", b"MZbinary", "application/octet-stream")},
    )
    assert exe_resp.status_code == 400

    fake_pdf_resp = client.post(
        "/api/v1/resumes/upload",
        files={"file": ("fake.pdf", b"not actually a pdf file", "application/pdf")},
    )
    assert fake_pdf_resp.status_code == 400

    monkeypatch.setattr(settings, "max_upload_bytes", 1024)
    oversized_resp = client.post(
        "/api/v1/resumes/upload",
        files={"file": ("huge.txt", b"A" * 1025, "text/plain")},
    )
    assert oversized_resp.status_code == 413


def test_ai_chat_and_cv_critic_endpoints(
    client: TestClient,
    db_session: Session,
) -> None:
    upsert_jobs(db_session, list(SEED_JOBS))
    client.put(
        "/api/v1/profile",
        json={
            "name": "Meera",
            "role": "Backend Engineer",
            "email": "meera@example.com",
            "phone": "+91 9876543210",
            "field": "Backend",
            "preferredLocation": "Remote, India",
            "workType": "Full-time",
            "stage": "Junior",
            "preferredCvFormat": "India",
            "skills": ["python", "fastapi", "postgresql"],
            "experience": ["Built FastAPI APIs serving 10K requests daily with 99% uptime."],
            "education": ["B.Tech CSE, 2025"],
        },
    )

    chat_resp = client.post(
        "/api/v1/ai/chat",
        json={"prompt": "Which jobs match my Python FastAPI skills?"},
    )
    assert chat_resp.status_code == 200
    chat_body = chat_resp.json()
    assert chat_body["providerUsed"] == "LOCAL_RUBRIC"
    assert chat_body["reply"]
    assert "Kestrel Cloud" in chat_body["reply"] or "Python" in chat_body["reply"]

    first_job_id = client.get("/api/v1/jobs?q=FastAPI").json()["items"][0]["id"]
    critic_resp = client.post(
        "/api/v1/ai/cv-critic",
        json={"jobId": first_job_id, "countryFormat": "India"},
    )
    assert critic_resp.status_code == 200
    critic_body = critic_resp.json()
    for field_name in (
        "overallScore",
        "verdict",
        "atsReport",
        "roleFitReport",
        "bulletImpactReport",
        "actionItems",
    ):
        assert field_name in critic_body
    assert 0 <= critic_body["overallScore"] <= 100
    assert isinstance(critic_body["actionItems"], list)


def test_applications_approval_first_guard(client: TestClient) -> None:
    blocked_create = client.post(
        "/api/v1/applications",
        json={
            "jobTitle": "Android Intern",
            "company": "Acme",
            "stage": "Applied",
            "approved": False,
        },
    )
    assert blocked_create.status_code == 400

    created = client.post(
        "/api/v1/applications",
        json={
            "jobTitle": "Android Intern",
            "company": "Acme",
            "stage": "Filling",
            "filledCount": 3,
            "totalQuestions": 6,
        },
    )
    assert created.status_code == 201
    app_id = created.json()["id"]
    assert created.json()["stage"] == "Filling"
    assert created.json()["approved"] is False

    blocked_patch = client.patch(
        f"/api/v1/applications/{app_id}",
        json={"stage": "Applied", "approved": False},
    )
    assert blocked_patch.status_code == 400

    approved_patch = client.patch(
        f"/api/v1/applications/{app_id}",
        json={"stage": "Applied", "approved": True},
    )
    assert approved_patch.status_code == 200
    assert approved_patch.json()["stage"] == "Applied"
    assert approved_patch.json()["approved"] is True


def test_outreach_generate_endpoint(client: TestClient) -> None:
    resp = client.post(
        "/api/v1/outreach/generate",
        json={
            "company": "NordStack GmbH",
            "role": "Junior Android Engineer",
            "countryFormat": "EU",
            "globalPerk": "Visa Sponsored",
            "recipientHint": "Maria",
        },
    )
    assert resp.status_code == 200
    body = resp.json()
    messages = body["messagesByPersona"]
    assert set(messages.keys()) == {"Recruiter", "HR", "HiringManager", "Referral"}
    assert len(set(messages.values())) == 4
    assert body["isSent"] is False


def test_telegram_webhook_secret_and_commands(
    client: TestClient,
    db_session: Session,
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    upsert_jobs(db_session, list(SEED_JOBS))
    client.post(
        "/api/v1/applications",
        json={
            "jobTitle": "Backend Intern",
            "company": "Kestrel Cloud",
            "stage": "Filling",
        },
    )

    secret = "test-webhook-secret-xyz"
    monkeypatch.setattr(settings, "telegram_webhook_secret", secret)

    sample_update = {
        "message": {
            "chat": {"id": 123456},
            "from": {"username": "tester", "first_name": "Vikash"},
            "text": "/start",
        }
    }

    missing_hdr = client.post("/api/v1/telegram/webhook", json=sample_update)
    assert missing_hdr.status_code == 403

    wrong_hdr = client.post(
        "/api/v1/telegram/webhook",
        headers={"X-Telegram-Bot-Api-Secret-Token": "wrong-secret"},
        json=sample_update,
    )
    assert wrong_hdr.status_code == 403

    headers = {"X-Telegram-Bot-Api-Secret-Token": secret}
    for cmd in ("/start", "/jobs", "/status", "/help"):
        update = {
            "message": {
                "chat": {"id": 123456},
                "from": {"username": "tester", "first_name": "Vikash"},
                "text": cmd,
            }
        }
        resp = client.post("/api/v1/telegram/webhook", headers=headers, json=update)
        assert resp.status_code == 200
        body = resp.json()
        assert body["ok"] is True
        assert body["handled"] is True
        assert body["command"] == cmd
        assert body["replyText"]
        assert body["delivered"] is False

    non_msg = client.post(
        "/api/v1/telegram/webhook",
        headers=headers,
        json={"update_id": 999},
    )
    assert non_msg.status_code == 200
    assert non_msg.json()["ok"] is True
    assert non_msg.json()["handled"] is False
