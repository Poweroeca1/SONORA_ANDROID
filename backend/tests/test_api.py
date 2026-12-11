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
