"""Cryptographic primitives, hashing, and token utilities for NEXUS Remote."""

import hashlib
import hmac
import secrets
from typing import Union


def generate_secure_token(nbytes: int = 32) -> str:
    """Generates a cryptographically strong URL-safe random string."""
    return secrets.token_urlsafe(nbytes)


def generate_pairing_pin() -> str:
    """Generates a 6-digit numeric pairing PIN with uniform distribution."""
    # Using secrets.randbelow to generate numbers between 000000 and 999999
    number = secrets.randbelow(1_000_000)
    return f"{number:06d}"


def hash_sha256(data: Union[str, bytes]) -> str:
    """Computes hex-encoded SHA-256 digest of data."""
    if isinstance(data, str):
        data = data.encode("utf-8")
    return hashlib.sha256(data).hexdigest()


def hmac_sha256(key: Union[str, bytes], data: Union[str, bytes]) -> str:
    """Computes hex-encoded HMAC-SHA256 signature."""
    if isinstance(key, str):
        key = key.encode("utf-8")
    if isinstance(data, str):
        data = data.encode("utf-8")
    return hmac.new(key, data, hashlib.sha256).hexdigest()


def verify_hmac(key: Union[str, bytes], data: Union[str, bytes], expected_hmac: str) -> bool:
    """Constant-time comparison of HMAC-SHA256 digest to prevent timing attacks."""
    actual = hmac_sha256(key, data)
    return hmac.compare_digest(actual, expected_hmac)


def compute_tls_fingerprint(cert_der_or_pem: bytes) -> str:
    """Computes the SHA-256 fingerprint formatted with colon separators (e.g. 'AA:BB:CC:...')."""
    # If PEM, strip headers/newlines
    if b"-----BEGIN CERTIFICATE-----" in cert_der_or_pem:
        import base64
        lines = cert_der_or_pem.decode("ascii").splitlines()
        b64_content = "".join([line for line in lines if not line.startswith("-----")])
        der_bytes = base64.b64decode(b64_content)
    else:
        der_bytes = cert_der_or_pem

    digest = hashlib.sha256(der_bytes).hexdigest().upper()
    return ":".join(digest[i : i + 2] for i in range(0, len(digest), 2))
