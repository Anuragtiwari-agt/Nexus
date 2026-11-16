"""Windows DPAPI (Data Protection API) wrapper for secure credential storage."""

import ctypes
from ctypes import wintypes
import sys
import logging

logger = logging.getLogger(__name__)


class DATA_BLOB(ctypes.Structure):
    _fields_ = [
        ("cbData", wintypes.DWORD),
        ("pbData", ctypes.POINTER(ctypes.c_byte)),
    ]


def encrypt_secret_dpapi(plaintext: bytes) -> bytes:
    """Encrypts raw bytes using the current Windows user's DPAPI master key.

    Returns ciphertext bytes, or plaintext fallback if non-Windows.
    """
    if sys.platform != "win32":
        logger.warning("DPAPI is only supported on Windows. Using unencrypted fallback.")
        return plaintext

    try:
        crypt32 = ctypes.windll.crypt32

        in_blob = DATA_BLOB()
        in_blob.cbData = len(plaintext)
        in_blob.pbData = ctypes.cast(
            (ctypes.c_byte * len(plaintext)).from_buffer_copy(plaintext),
            ctypes.POINTER(ctypes.c_byte),
        )

        out_blob = DATA_BLOB()

        # CryptProtectData(pDataIn, szDataDescr, pOptionalEntropy, pvReserved, pPromptStruct, dwFlags, pDataOut)
        success = crypt32.CryptProtectData(
            ctypes.byref(in_blob),
            "NEXUS Remote Secret",
            None,
            None,
            None,
            0,
            ctypes.byref(out_blob),
        )

        if not success:
            raise ctypes.WinError()

        encrypted_data = ctypes.string_at(out_blob.pbData, out_blob.cbData)
        ctypes.windll.kernel32.LocalFree(out_blob.pbData)
        return encrypted_data
    except Exception as e:
        logger.error("Failed to encrypt with DPAPI: %s", e)
        raise RuntimeError(f"DPAPI encryption failure: {e}") from e


def decrypt_secret_dpapi(ciphertext: bytes) -> bytes:
    """Decrypts ciphertext bytes previously encrypted via Windows DPAPI.

    Returns original plaintext bytes.
    """
    if sys.platform != "win32":
        return ciphertext

    try:
        crypt32 = ctypes.windll.crypt32

        in_blob = DATA_BLOB()
        in_blob.cbData = len(ciphertext)
        in_blob.pbData = ctypes.cast(
            (ctypes.c_byte * len(ciphertext)).from_buffer_copy(ciphertext),
            ctypes.POINTER(ctypes.c_byte),
        )

        out_blob = DATA_BLOB()

        success = crypt32.CryptUnprotectData(
            ctypes.byref(in_blob),
            None,
            None,
            None,
            None,
            0,
            ctypes.byref(out_blob),
        )

        if not success:
            raise ctypes.WinError()

        decrypted_data = ctypes.string_at(out_blob.pbData, out_blob.cbData)
        ctypes.windll.kernel32.LocalFree(out_blob.pbData)
        return decrypted_data
    except Exception as e:
        logger.error("Failed to decrypt with DPAPI: %s", e)
        raise RuntimeError(f"DPAPI decryption failure: {e}") from e
