"""Security package initialization."""

from app.security.crypto import (
    generate_secure_token,
    generate_pairing_pin,
    hash_sha256,
    hmac_sha256,
    verify_hmac,
    compute_tls_fingerprint,
)
from app.security.dpapi import encrypt_secret_dpapi, decrypt_secret_dpapi
from app.security.tls import tls_manager
from app.security.pairing import pairing_service
from app.security.rbac import gatekeeper
from app.security.rate_limiter import rate_limiter
from app.security.audit import audit_logger

__all__ = [
    "generate_secure_token",
    "generate_pairing_pin",
    "hash_sha256",
    "hmac_sha256",
    "verify_hmac",
    "compute_tls_fingerprint",
    "encrypt_secret_dpapi",
    "decrypt_secret_dpapi",
    "tls_manager",
    "pairing_service",
    "gatekeeper",
    "rate_limiter",
    "audit_logger",
]
