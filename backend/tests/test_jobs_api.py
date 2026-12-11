import json

import main
from fastapi.testclient import TestClient

client = TestClient(main.app)


class FakeResponse:
    def __init__(self, payload=None, content=b"", headers=None):
        self._payload = payload or {}
        self.content = content
        self.headers = headers or {"content-type": "application/json"}

    def raise_for_status(self):
        return None

    def json(self):
        return self._payload


def setup_provider(monkeypatch):
    monkeypatch.setenv("SONORA_MUSIC_PROVIDER", "ace_step")
    monkeypatch.setenv("SONORA_ACE_STEP_URL", "https://music.example.test")
    monkeypatch.setenv("SONORA_ACE_STEP_API_KEY", "test-token")
    main._jobs.clear()


def test_create_job_requires_configured_provider(monkeypatch):
    monkeypatch.delenv("SONORA_MUSIC_PROVIDER", raising=False)
    monkeypatch.delenv("SONORA_ACE_STEP_URL", raising=False)
    response = client.post(
        "/api/music/jobs",
        json={"prompt": "Hungarian trap with reggaeton chorus", "duration_seconds": 180},
    )
    assert response.status_code == 503


def test_create_job_submits_full_song_to_ace_step(monkeypatch):
    setup_provider(monkeypatch)
    captured = {}

    def fake_post(url, json=None, headers=None, timeout=None):
        captured.update(url=url, json=json, headers=headers, timeout=timeout)
        return FakeResponse({"data": {"task_id": "ace-task-123", "status": "queued"}, "code": 200})

    monkeypatch.setattr(main.httpx, "post", fake_post)
    response = client.post(
        "/api/music/jobs",
        json={
            "prompt": "Hungarian trap, aggressive reggaeton chorus",
            "lyrics": "[Verse]\nÉjjel indul a város",
            "duration_seconds": 180,
            "vocal_language": "hu",
            "bpm": 100,
            "instrumental": False,
        },
    )

    assert response.status_code == 202
    body = response.json()
    assert body["status"] == "queued"
    assert body["duration_seconds"] == 180
    assert body["provider"] == "ace_step"
    assert captured["url"] == "https://music.example.test/release_task"
    assert captured["json"]["audio_duration"] == 180
    assert captured["json"]["vocal_language"] == "hu"
    assert captured["json"]["bpm"] == 100
    assert captured["json"]["lyrics"].startswith("[Verse]")
    assert captured["json"]["thinking"] is True
    assert captured["headers"]["Authorization"] == "Bearer test-token"


def test_create_job_rejects_duration_over_five_minutes():
    response = client.post(
        "/api/music/jobs",
        json={"prompt": "Hungarian trap song", "duration_seconds": 301},
    )
    assert response.status_code == 422


def test_job_status_maps_ace_step_success_result(monkeypatch):
    setup_provider(monkeypatch)
    main._jobs["sonora-job-1"] = {
        "provider_task_id": "ace-task-1",
        "duration_seconds": 120,
        "provider": "ace_step",
        "status": "queued",
        "result": None,
        "error": None,
    }
    result = [{"file": "/v1/audio?path=%2Ftmp%2Fsonora.wav", "status": 1, "metas": {"duration": 120}}]

    def fake_post(url, json=None, headers=None, timeout=None):
        assert url == "https://music.example.test/query_result"
        assert json == {"task_id_list": ["ace-task-1"]}
        return FakeResponse({"data": [{"task_id": "ace-task-1", "status": 1, "result": json_module.dumps(result)}], "code": 200})

    json_module = json
    monkeypatch.setattr(main.httpx, "post", fake_post)
    response = client.get("/api/music/jobs/sonora-job-1")

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "succeeded"
    assert body["audio_url"] == "/api/music/jobs/sonora-job-1/audio"
    assert body["result"]["duration_seconds"] == 120


def test_job_status_returns_not_found_for_unknown_job():
    main._jobs.clear()
    response = client.get("/api/music/jobs/missing")
    assert response.status_code == 404
