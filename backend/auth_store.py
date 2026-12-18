"""Supabase-backed authentication and REST persistence helpers.

Only the publishable key is used to validate user sessions. The service-role
key is used server-side for privileged persistence and must never reach clients.
"""
from __future__ import annotations

import os
from typing import Any

import httpx
from fastapi import Header, HTTPException


def _supabase_config() -> tuple[str, str, str]:
    base = os.getenv("SUPABASE_URL", "").strip().rstrip("/")
    publishable = os.getenv("SUPABASE_PUBLISHABLE_KEY", "").strip()
    service_role = os.getenv("SUPABASE_SERVICE_ROLE_KEY", "").strip()
    if not base or not publishable:
        raise HTTPException(status_code=503, detail="Supabase authentication is not configured")
    return base, publishable, service_role


def require_user(authorization: str | None = Header(default=None)) -> dict[str, Any]:
    if not authorization or not authorization.lower().startswith("bearer "):
        raise HTTPException(status_code=401, detail="A valid Supabase access token is required")
    base, publishable, _ = _supabase_config()
    token = authorization.split(" ", 1)[1].strip()
    if not token:
        raise HTTPException(status_code=401, detail="A valid Supabase access token is required")
    try:
        response = httpx.get(
            f"{base}/auth/v1/user",
            headers={"apikey": publishable, "Authorization": f"Bearer {token}"},
            timeout=10.0,
        )
        if response.status_code != 200:
            raise HTTPException(status_code=401, detail="Supabase session is invalid or expired")
        user = response.json()
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=503, detail="Supabase authentication service is unavailable") from exc
    if not isinstance(user, dict) or not user.get("id"):
        raise HTTPException(status_code=401, detail="Supabase returned an invalid user session")
    return user


class SupabaseRepository:
    def __init__(self) -> None:
        self.base, self.publishable, self.service_role = _supabase_config()
        if not self.service_role:
            raise RuntimeError("SUPABASE_SERVICE_ROLE_KEY is required for server-side job persistence")

    def _headers(self, prefer: str = "return=representation") -> dict[str, str]:
        return {
            "apikey": self.service_role,
            "Authorization": f"Bearer {self.service_role}",
            "Content-Type": "application/json",
            "Prefer": prefer,
        }

    def insert_job(self, record: dict[str, Any]) -> dict[str, Any]:
        response = httpx.post(
            f"{self.base}/rest/v1/sonora_generation_jobs",
            json=record,
            headers=self._headers(),
            timeout=15.0,
        )
        response.raise_for_status()
        rows = response.json()
        return rows[0] if isinstance(rows, list) and rows else record

    def get_job(self, job_id: str, user_id: str) -> dict[str, Any] | None:
        response = httpx.get(
            f"{self.base}/rest/v1/sonora_generation_jobs",
            params={"id": f"eq.{job_id}", "user_id": f"eq.{user_id}", "select": "*", "limit": "1"},
            headers=self._headers("return=representation"),
            timeout=15.0,
        )
        response.raise_for_status()
        rows = response.json()
        return rows[0] if isinstance(rows, list) and rows else None

    def update_job(self, job_id: str, user_id: str, changes: dict[str, Any]) -> None:
        response = httpx.patch(
            f"{self.base}/rest/v1/sonora_generation_jobs",
            params={"id": f"eq.{job_id}", "user_id": f"eq.{user_id}"},
            json=changes,
            headers=self._headers("return=minimal"),
            timeout=15.0,
        )
        response.raise_for_status()


def auth_required() -> bool:
    return os.getenv("SONORA_AUTH_REQUIRED", "false").strip().lower() == "true"


def persistence_configured() -> bool:
    return all(os.getenv(key, "").strip() for key in (
        "SUPABASE_URL", "SUPABASE_PUBLISHABLE_KEY", "SUPABASE_SERVICE_ROLE_KEY"
    ))


def optional_user(authorization: str | None = Header(default=None)) -> dict[str, Any] | None:
    if not auth_required():
        return None
    return require_user(authorization)
