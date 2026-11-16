"""Role-Based Access Control (RBAC) and permission gatekeeper."""

from typing import Dict, List, Optional
import logging
from app.database.models import PairedDevice

logger = logging.getLogger(__name__)

# Map of action prefixes to required permission scope
ACTION_PERMISSION_MAP: Dict[str, str] = {
    "system.": "system",
    "input.": "input",
    "file.": "files",
    "power.": "power",
    "app.": "apps",
    "media.": "media",
    "clipboard.": "clipboard",
    "screen.": "screen",
    "auth.": "public",  # Handshake handled separately
}


class PermissionGatekeeper:
    """Verifies that authenticated devices possess required permissions for actions."""

    @staticmethod
    def get_required_permission(action: str) -> Optional[str]:
        for prefix, scope in ACTION_PERMISSION_MAP.items():
            if action.startswith(prefix):
                return scope
        return None

    @classmethod
    def is_action_allowed(cls, device: PairedDevice, action: str) -> bool:
        if device.is_blocked:
            logger.warning("Access denied: Device '%s' is blocked/revoked.", device.device_id)
            return False

        required_scope = cls.get_required_permission(action)
        if required_scope is None or required_scope == "public":
            return True

        device_permissions: List[str] = device.get_permissions()
        allowed = required_scope in device_permissions
        if not allowed:
            logger.warning(
                "Access denied: Device '%s' lacks required permission '%s' for action '%s'.",
                device.device_id,
                required_scope,
                action,
            )
        return allowed


gatekeeper = PermissionGatekeeper()
