"""SONORA AI Studio API.

The legacy MusicGen endpoint remains a short-clip prototype. Full-song jobs
use an optional ACE-Step 1.5 server configured through environment variables.
No model weights are downloaded by this API process.
"""
import io
import json
import os
import threading
import uuid
from typing import Any
from urllib.parse import parse_qs, urlencode, urljoin, urlsplit

import httpx
from fastapi import Depends, FastAPI, HTTPException
from fastapi.responses import Response, StreamingResponse
from pydantic import BaseModel, Field

from engine_catalog import get_engine_catalog
from auth_store import optional_user

APP_NAME = "SONORA AI Studio API"
MODEL_ID = os.getenv("SONORA_MUSIC_MODEL", "facebook/musicgen-small")
MAX_SECONDS = int(os.getenv("SONORA_MAX_GENERATION_SECONDS", "30"))
MAX_SONG_SECONDS = 300
ACE_TIMEOUT_SECONDS = float(os.getenv("SONORA_ACE_STEP_TIMEOUT_SECONDS", "30"))

app = FastAPI(title=APP_NAME, version="0.2.0")
_model = None
_processor = None
_model_lock = threading.Lock()
_jobs: dict[str, dict[str, Any]] = {}


class MusicRequest(BaseModel):
    prompt: str = Field(min_length=3, max_length=500)
    duration_seconds: int = Field(default=15, ge=1, le=30)
    genre: str = Field(default="pop", max_length=80)
    mood: str = Field(default="energetic", max_length=80)
    instrumental: bool = True


class MusicJobRequest(BaseModel):
    prompt: str = Field(min_length=3, max_length=1000)
    lyrics: str = Field(default="", max_length=12000)
    duration_seconds: int = Field(default=180, ge=10, le=MAX_SONG_SECONDS)
    vocal_language: str = Field(default="hu", min_length=2, max_length=12)
    bpm: int | None = Field(default=None, ge=30, le=300)
    key_scale: str = Field(default="", max_length=40)
    time_signature: str = Field(default="4", max_length=8)
    instrumental: bool = False
    model: str = Field(default="acestep-v15-turbo", max_length=80)


def ace_step_configured() -> bool:
    return (
        os.getenv("SONORA_MUSIC_PROVIDER", "").strip().lower() == "ace_step"
        and bool(os.getenv("SONORA_ACE_STEP_URL", "").strip())
    )


def ace_step_base_url() -> str:
    return os.getenv("SONORA_ACE_STEP_URL", "").strip().rstrip("/") + "/"


def ace_step_headers() -> dict[str, str]:
    headers = {"Content-Type": "application/json"}
    token = os.getenv("SONORA_ACE_STEP_API_KEY", "").strip()
    if token:
        headers["Authorization"] = f"Bearer {token}"
    return headers


def normalize_ace_audio_path(candidate: str) -> str | None:
    """Accept only ACE-Step's documented relative audio URL and normalize it.

    The provider returns paths such as /v1/audio?path=%2Ftmp%2Ftrack.wav.
    Never follow an absolute URL, alternate endpoint, or extra query parameter.
    """
    if not isinstance(candidate, str) or any(ord(char) < 32 for char in candidate):
        return None
    try:
        parsed = urlsplit(candidate)
        query = parse_qs(parsed.query, keep_blank_values=True, strict_parsing=True)
    except ValueError:
        return None

    if parsed.scheme or parsed.netloc or parsed.fragment or parsed.path != "/v1/audio":
        return None
    if set(query) != {"path"} or len(query["path"]) != 1:
        return None

    audio_path = query["path"][0]
    if not audio_path.startswith("/") or chr(92) in audio_path:
        return None
    if any(part in {".", ".."} for part in audio_path.split("/")):
        return None
    if any(ord(char) < 32 for char in audio_path):
        return None

    return "/v1/audio?" + urlencode({"path": audio_path})


def unwrap_ace_response(response: httpx.Response) -> Any:
    response.raise_for_status()
    payload = response.json()
    if not isinstance(payload, dict) or payload.get("code", 200) != 200:
        detail = payload.get("error", "ACE-Step returned an invalid response") if isinstance(payload, dict) else "ACE-Step returned an invalid response"
        raise RuntimeError(str(detail))
    return payload.get("data")


def get_model():
    global _model, _processor
    if _model is not None and _processor is not None:
        return _processor, _model
    with _model_lock:
        if _model is None:
            try:
                import torch

                device = "cuda" if torch.cuda.is_available() else "cpu"
                from transformers import AutoProcessor, MusicgenForConditionalGeneration

                _processor = AutoProcessor.from_pretrained(MODEL_ID)
                _model = MusicgenForConditionalGeneration.from_pretrained(MODEL_ID)
                _model.to(device)
                _model.eval()
            except Exception as exc:
                _processor = None
                _model = None
                raise RuntimeError(f"Could not load model {MODEL_ID}: {exc}") from exc
    return _processor, _model


@app.get("/health")
def health():
    return {
        "service": APP_NAME,
        "status": "ok",
        "model": MODEL_ID,
        "model_loaded": _model is not None,
        "max_generation_seconds": min(MAX_SECONDS, 30),
        "max_song_seconds": MAX_SONG_SECONDS,
        "music_provider": os.getenv("SONORA_MUSIC_PROVIDER", "not_configured"),
        "ace_step_configured": ace_step_configured(),
        "device": "remote" if ace_step_configured() else "uninitialized",
    }


@app.get("/api/engines")
def list_engines():
    """Return an honest capability and configuration inventory for the app."""
    return {"engines": get_engine_catalog(os.environ)}


@app.post("/api/music/jobs", status_code=202)
def create_music_job(request: MusicJobRequest, user: dict[str, Any] | None = Depends(optional_user)):
    if not ace_step_configured():
        raise HTTPException(
            status_code=503,
            detail="Full-song generation is not configured. Set SONORA_MUSIC_PROVIDER=ace_step and SONORA_ACE_STEP_URL on the backend.",
        )

    prompt = request.prompt.strip()
    if request.instrumental:
        prompt = f"{prompt}. Instrumental music, no vocals."

    provider_payload: dict[str, Any] = {
        "prompt": prompt,
        "lyrics": "" if request.instrumental else request.lyrics,
        "thinking": True,
        "vocal_language": request.vocal_language,
        "audio_format": "wav",
        "audio_duration": request.duration_seconds,
        "task_type": "text2music",
        "model": request.model,
        "batch_size": 1,
        "use_random_seed": True,
        "use_cot_caption": True,
    }
    if request.bpm is not None:
        provider_payload["bpm"] = request.bpm
    if request.key_scale:
        provider_payload["key_scale"] = request.key_scale
    if request.time_signature:
        provider_payload["time_signature"] = request.time_signature

    try:
        response = httpx.post(
            urljoin(ace_step_base_url(), "release_task"),
            json=provider_payload,
            headers=ace_step_headers(),
            timeout=ACE_TIMEOUT_SECONDS,
        )
        data = unwrap_ace_response(response)
    except (httpx.HTTPError, ValueError, RuntimeError) as exc:
        raise HTTPException(status_code=502, detail=f"ACE-Step task submission failed: {exc}") from exc

    provider_task_id = data.get("task_id") if isinstance(data, dict) else None
    if not provider_task_id:
        raise HTTPException(status_code=502, detail="ACE-Step did not return a task_id")

    job_id = str(uuid.uuid4())
    _jobs[job_id] = {
        "provider_task_id": str(provider_task_id),
        "duration_seconds": request.duration_seconds,
        "provider": "ace_step",
        "status": "queued",
        "result": None,
        "audio_path": None,
        "error": None,
    }
    return {
        "job_id": job_id,
        "provider": "ace_step",
        "status": "queued",
        "duration_seconds": request.duration_seconds,
        "status_url": f"/api/music/jobs/{job_id}",
    }


def _parse_ace_result(raw_result: Any) -> dict[str, Any]:
    if isinstance(raw_result, str):
        raw_result = json.loads(raw_result)
    if isinstance(raw_result, list):
        raw_result = raw_result[0] if raw_result else {}
    if not isinstance(raw_result, dict):
        return {}
    return raw_result


@app.get("/api/music/jobs/{job_id}")
def get_music_job(job_id: str, user: dict[str, Any] | None = Depends(optional_user)):
    job = _jobs.get(job_id)
    if job is None:
        raise HTTPException(status_code=404, detail="Music job not found")

    if job["status"] in ("queued", "processing"):
        try:
            response = httpx.post(
                urljoin(ace_step_base_url(), "query_result"),
                json={"task_id_list": [job["provider_task_id"]]},
                headers=ace_step_headers(),
                timeout=ACE_TIMEOUT_SECONDS,
            )
            data = unwrap_ace_response(response)
        except (httpx.HTTPError, ValueError, RuntimeError) as exc:
            raise HTTPException(status_code=502, detail=f"ACE-Step status query failed: {exc}") from exc

        items = data if isinstance(data, list) else []
        item = next(
            (entry for entry in items if isinstance(entry, dict) and str(entry.get("task_id")) == job["provider_task_id"]),
            None,
        )
        if item is not None:
            provider_status = int(item.get("status", 0))
            if provider_status == 1:
                try:
                    result = _parse_ace_result(item.get("result"))
                except (TypeError, ValueError, json.JSONDecodeError):
                    result = {}
                audio_path = normalize_ace_audio_path(result.get("file", ""))
                if audio_path is None:
                    job["status"] = "failed"
                    job["error"] = "ACE-Step completed without a valid audio file path"
                else:
                    job["status"] = "succeeded"
                    job["audio_path"] = audio_path
                    metas = result.get("metas") if isinstance(result.get("metas"), dict) else {}
                    job["result"] = {
                        "duration_seconds": metas.get("duration", job["duration_seconds"]),
                        "bpm": metas.get("bpm"),
                        "key_scale": metas.get("keyscale"),
                        "time_signature": metas.get("timesignature"),
                        "seed": result.get("seed_value"),
                        "model": result.get("dit_model"),
                    }
            elif provider_status == 2:
                job["status"] = "failed"
                job["error"] = "ACE-Step generation failed"
            else:
                job["status"] = "processing"

    response_body = {
        "job_id": job_id,
        "provider": job["provider"],
        "status": job["status"],
        "duration_seconds": job["duration_seconds"],
    }
    if job["result"] is not None:
        response_body["result"] = job["result"]
        response_body["audio_url"] = f"/api/music/jobs/{job_id}/audio"
    if job["error"]:
        response_body["error"] = job["error"]
    return response_body


@app.get("/api/music/jobs/{job_id}/audio")
def download_music_job_audio(job_id: str, user: dict[str, Any] | None = Depends(optional_user)):
    job = _jobs.get(job_id)
    if job is None:
        raise HTTPException(status_code=404, detail="Music job not found")
    if job["status"] != "succeeded" or not job["audio_path"]:
        raise HTTPException(status_code=409, detail="Music generation is not complete")

    try:
        response = httpx.get(
            urljoin(ace_step_base_url(), job["audio_path"].lstrip("/")),
            headers=ace_step_headers(),
            timeout=120.0,
        )
        response.raise_for_status()
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=502, detail=f"ACE-Step audio download failed: {exc}") from exc

    media_type = response.headers.get("content-type", "audio/wav").split(";")[0]
    return Response(
        content=response.content,
        media_type=media_type,
        headers={"Content-Disposition": 'attachment; filename="sonora-generated.wav"'},
    )


@app.post("/api/music/generate")
def generate_music(request: MusicRequest):
    """Legacy MusicGen short-clip prototype; not the full-song provider."""
    seconds = min(request.duration_seconds, MAX_SECONDS, 30)
    if seconds < 1:
        raise HTTPException(status_code=422, detail="duration_seconds must be positive")
    prompt = (
        f"{request.genre} music, {request.mood} mood. "
        f"{request.prompt}. "
        + ("Instrumental, no vocals." if request.instrumental else "Vocals may be included.")
    )
    try:
        import numpy as np
        import torch
        from scipy.io.wavfile import write as write_wav

        processor, model = get_model()
        inputs = processor(text=[prompt], padding=True, return_tensors="pt")
        device = next(model.parameters()).device
        inputs = {key: value.to(device) for key, value in inputs.items()}
        sample_rate = int(model.config.audio_encoder.sampling_rate)
        max_new_tokens = max(1, int(seconds * 50))
        with torch.inference_mode():
            audio_values = model.generate(
                **inputs,
                do_sample=True,
                guidance_scale=3,
                max_new_tokens=max_new_tokens,
            )
        audio = audio_values[0, 0].detach().float().cpu().numpy()
        audio = np.clip(audio, -1.0, 1.0)
        pcm = (audio * 32767).astype(np.int16)
        output = io.BytesIO()
        write_wav(output, sample_rate, pcm)
        output.seek(0)
        headers = {
            "Content-Disposition": 'attachment; filename="sonora-generated.wav"',
            "X-SONORA-Model": MODEL_ID,
            "X-SONORA-Duration-Limit": str(seconds),
        }
        return StreamingResponse(output, media_type="audio/wav", headers=headers)
    except RuntimeError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Generation failed: {exc}") from exc
