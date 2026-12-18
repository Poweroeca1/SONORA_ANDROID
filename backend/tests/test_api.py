from fastapi.testclient import TestClient

from main import app

client = TestClient(app)


def test_health_reports_music_service_and_duration_limit():
    response = client.get("/health")
    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "ok"
    assert body["service"] == "SONORA AI Studio API"
    assert body["max_generation_seconds"] <= 30


def test_generation_rejects_too_short_prompt():
    response = client.post(
        "/api/music/generate",
        json={"prompt": "x", "duration_seconds": 5},
    )
    assert response.status_code == 422


def test_generation_rejects_duration_over_prototype_limit():
    response = client.post(
        "/api/music/generate",
        json={"prompt": "dark energetic trap beat", "duration_seconds": 31},
    )
    assert response.status_code == 422


def test_generation_rejects_duration_below_one_second():
    response = client.post(
        "/api/music/generate",
        json={"prompt": "dark energetic trap beat", "duration_seconds": 0},
    )
    assert response.status_code == 422


def test_engine_catalog_endpoint_reports_integration_state():
    response = client.get("/api/engines")
    assert response.status_code == 200
    engines = {item["id"]: item for item in response.json()["engines"]}
    assert engines["music_full_song"]["status"] in {"configured", "not_configured"}
    assert engines["video_generation"]["ready"] is False
    assert engines["library_storage"]["ready"] is False


def test_full_song_job_endpoint_requires_supabase_session_when_auth_enabled(monkeypatch):
    monkeypatch.setenv("SONORA_AUTH_REQUIRED", "true")
    response = client.post(
        "/api/music/jobs",
        json={"prompt": "dark Hungarian trap beat"},
    )
    assert response.status_code == 401
