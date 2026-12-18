from engine_catalog import get_engine_catalog


def test_catalog_lists_core_studio_engines():
    catalog = get_engine_catalog({})
    names = {engine["id"] for engine in catalog}
    assert {
        "music_full_song", "music_short_clip", "video_generation",
        "lyric_video", "stem_separation", "audio_mastering",
        "voice_profiles", "library_storage",
    }.issubset(names)


def test_full_song_engine_is_configured_only_with_provider_and_url():
    catalog = {item["id"]: item for item in get_engine_catalog({
        "SONORA_MUSIC_PROVIDER": "ace_step",
        "SONORA_ACE_STEP_URL": "https://music.example.test",
    })}
    assert catalog["music_full_song"]["status"] == "configured"
    assert catalog["music_full_song"]["provider"] == "ace_step"


def test_full_song_engine_is_not_configured_when_url_is_missing():
    catalog = {item["id"]: item for item in get_engine_catalog({
        "SONORA_MUSIC_PROVIDER": "ace_step",
    })}
    assert catalog["music_full_song"]["status"] == "not_configured"


def test_unimplemented_engines_are_not_reported_as_ready():
    catalog = {item["id"]: item for item in get_engine_catalog({})}
    for engine_id in ("video_generation", "lyric_video", "stem_separation", "audio_mastering", "voice_profiles", "library_storage"):
        assert catalog[engine_id]["status"] == "not_integrated"
        assert catalog[engine_id]["ready"] is False
