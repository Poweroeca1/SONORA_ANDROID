"""Central capability catalog for the SONORA studio engines.

The catalog deliberately distinguishes implemented/configured engines from planned
integrations. It never reports an engine as ready merely because a URL is present.
"""
from collections.abc import Mapping
from typing import Any


def get_engine_catalog(env: Mapping[str, str]) -> list[dict[str, Any]]:
    music_configured = (
        env.get("SONORA_MUSIC_PROVIDER", "").strip().lower() == "ace_step"
        and bool(env.get("SONORA_ACE_STEP_URL", "").strip())
    )
    return [
        {
            "id": "music_full_song",
            "name": "Full-song generation",
            "category": "music",
            "provider": "ace_step",
            "status": "configured" if music_configured else "not_configured",
            "ready": music_configured,
            "max_duration_seconds": 300,
        },
        {
            "id": "music_short_clip",
            "name": "Short music clips",
            "category": "music",
            "provider": "musicgen",
            "status": "implemented_prototype",
            "ready": False,
            "max_duration_seconds": 30,
        },
        *[
            {
                "id": engine_id,
                "name": name,
                "category": category,
                "provider": None,
                "status": "not_integrated",
                "ready": False,
            }
            for engine_id, name, category in (
                ("video_generation", "AI video generation", "video"),
                ("lyric_video", "Lyric-video rendering", "video"),
                ("stem_separation", "Audio stem separation", "audio"),
                ("audio_mastering", "Audio mastering", "audio"),
                ("voice_profiles", "Consent-based voice profiles", "voice"),
                ("library_storage", "Persistent project and media library", "storage"),
            )
        ],
    ]
