from unittest.mock import Mock, patch

import pytest
from fastapi import HTTPException

from auth_store import require_user, persistence_configured


def test_auth_rejects_missing_bearer_token():
    with pytest.raises(HTTPException) as error:
        require_user(None)
    assert error.value.status_code == 401


@patch.dict("os.environ", {
    "SUPABASE_URL": "https://project.supabase.co",
    "SUPABASE_PUBLISHABLE_KEY": "sb_publishable_test",
})
@patch("auth_store.httpx.get")
def test_auth_validates_token_with_supabase(mock_get):
    mock_get.return_value = Mock(status_code=200, json=lambda: {"id": "user-123"})
    user = require_user("Bearer access-token")
    assert user["id"] == "user-123"
    assert mock_get.call_args.kwargs["headers"]["Authorization"] == "Bearer access-token"


@patch.dict("os.environ", {}, clear=True)
def test_persistence_requires_all_server_configuration():
    assert persistence_configured() is False


@patch.dict("os.environ", {
    "SUPABASE_URL": "https://project.supabase.co",
    "SUPABASE_PUBLISHABLE_KEY": "sb_publishable_test",
    "SUPABASE_SERVICE_ROLE_KEY": "server-only-test",
})
def test_persistence_configuration_is_detected():
    assert persistence_configured() is True
