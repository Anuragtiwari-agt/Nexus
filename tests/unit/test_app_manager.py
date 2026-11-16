"""Unit tests for Application Manager and Approved Launchers."""

import pytest
from app.modules.app_manager.service import app_manager_service


def test_list_approved_apps():
    apps = app_manager_service.list_approved_apps()
    assert len(apps) >= 4
    app_ids = [a["id"] for a in apps]
    assert "notepad" in app_ids
    assert "calculator" in app_ids


def test_launch_unapproved_app_rejected():
    with pytest.raises(PermissionError) as exc_info:
        app_manager_service.launch_approved_app("arbitrary_malware.exe")
    assert "not in the approved applications registry" in str(exc_info.value).lower()


def test_list_running_apps():
    apps = app_manager_service.list_running_apps()
    assert isinstance(apps, list)
    if apps:
        first = apps[0]
        assert "hwnd" in first
        assert "title" in first
        assert "process_name" in first
