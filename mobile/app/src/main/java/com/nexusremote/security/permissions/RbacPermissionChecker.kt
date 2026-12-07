package com.nexusremote.security.permissions

import com.nexusremote.core.constants.ProtocolConstants
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mirrors desktop app/security/rbac.py permission mapping so the Android UI
 * proactively disables unauthorized controls and shows clear status.
 */
@Singleton
class RbacPermissionChecker @Inject constructor() {

    private val prefixToScope = mapOf(
        "system." to ProtocolConstants.SCOPE_SYSTEM,
        "input." to ProtocolConstants.SCOPE_INPUT,
        "file." to ProtocolConstants.SCOPE_FILES,
        "power." to ProtocolConstants.SCOPE_POWER,
        "app." to ProtocolConstants.SCOPE_APPS,
        "media." to ProtocolConstants.SCOPE_MEDIA,
        "clipboard." to ProtocolConstants.SCOPE_CLIPBOARD,
        "screen." to ProtocolConstants.SCOPE_SCREEN,
    )

    fun requiredScopeForAction(action: String): String? {
        if (action == ProtocolConstants.ACTION_AUTH_HANDSHAKE) return null
        return prefixToScope.entries.firstOrNull { action.startsWith(it.key) }?.value
    }

    fun isActionPermitted(grantedScopes: Set<String>, action: String): Boolean {
        val required = requiredScopeForAction(action) ?: return true
        return grantedScopes.contains(required)
    }
}
