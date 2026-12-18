import pytest

from main import normalize_ace_audio_path


@pytest.mark.parametrize(
    "candidate",
    [
        "/v1/audio?path=%2Ftmp%2Fsonora.wav",
        "/v1/audio?path=%2Ftmp%2Faudio%20track.wav",
    ],
)
def test_normalize_ace_audio_path_accepts_documented_provider_urls(candidate):
    normalized = normalize_ace_audio_path(candidate)

    assert normalized is not None
    assert normalized.startswith("/v1/audio?path=")
    assert "sonora.wav" in normalized or "audio%20track.wav" in normalized or "audio+track.wav" in normalized or "audio+track.wav" in normalized


@pytest.mark.parametrize(
    "candidate",
    [
        "https://attacker.example/v1/audio?path=%2Ftmp%2Fa.wav",
        "//attacker.example/v1/audio?path=%2Ftmp%2Fa.wav",
        "/other?path=%2Ftmp%2Fa.wav",
        "/v1/audio?path=%2Ftmp%2Fa.wav&token=secret",
        "/v1/audio?path=%2Ftmp%2Fa.wav&path=%2Ftmp%2Fb.wav",
        "/v1/audio",
        "/v1/audio?path=",
        "/v1/audio?path=relative.wav",
        "/v1/audio?path=%2Ftmp%5C..%5Csecret.wav",
        "/v1/audio?path=%2Ftmp%2Fa.wav#fragment",
    ],
)
def test_normalize_ace_audio_path_rejects_untrusted_or_ambiguous_urls(candidate):
    assert normalize_ace_audio_path(candidate) is None
