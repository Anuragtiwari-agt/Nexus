"""Unit tests for Windows DPAPI secret protection round-trip."""

import sys
import pytest
from app.security.dpapi import encrypt_secret_dpapi, decrypt_secret_dpapi


def test_dpapi_round_trip():
    secret_text = b"SuperSecretDatabaseEncryptionKey-2026!#"
    encrypted = encrypt_secret_dpapi(secret_text)

    if sys.platform == "win32":
        # Ciphertext must differ from plaintext on Windows
        assert encrypted != secret_text

    decrypted = decrypt_secret_dpapi(encrypted)
    assert decrypted == secret_text
