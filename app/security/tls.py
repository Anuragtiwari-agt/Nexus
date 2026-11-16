"""TLS Certificate Management and Auto-Generation for Local HTTPS/WSS."""

import datetime
from datetime import timezone
import ipaddress
import logging
from pathlib import Path
import socket
from typing import Tuple

from cryptography import x509
from cryptography.x509.oid import NameOID
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import rsa
from cryptography.hazmat.primitives import serialization

from app.config import settings
from app.security.crypto import compute_tls_fingerprint

logger = logging.getLogger(__name__)


class TLSManager:
    """Handles generation, storage, and retrieval of local TLS certificates."""

    def __init__(self, cert_path: Path | None = None, key_path: Path | None = None):
        self.cert_path = cert_path or settings.tls_cert_path
        self.key_path = key_path or settings.tls_key_path

    def get_or_create_certificate(self) -> Tuple[Path, Path, str]:
        """Ensures valid TLS certificate and key exist on disk.

        Returns (cert_path, key_path, sha256_fingerprint).
        """
        if self.cert_path.exists() and self.key_path.exists():
            cert_bytes = self.cert_path.read_bytes()
            fingerprint = compute_tls_fingerprint(cert_bytes)
            logger.info("Loaded existing TLS certificate. Fingerprint: %s", fingerprint)
            return self.cert_path, self.key_path, fingerprint

        return self.generate_self_signed_certificate()

    def generate_self_signed_certificate(self) -> Tuple[Path, Path, str]:
        """Generates a self-signed X.509 certificate with Subject Alternative Names."""
        logger.info("Generating new self-signed TLS certificate for local agent...")
        self.cert_path.parent.mkdir(parents=True, exist_ok=True)

        private_key = rsa.generate_private_key(
            public_exponent=65537,
            key_size=2048,
        )

        hostname = socket.gethostname()
        san_list = [
            x509.DNSName("localhost"),
            x509.DNSName(hostname),
            x509.IPAddress(ipaddress.IPv4Address("127.0.0.1")),
        ]

        # Attempt to discover local LAN IP addresses to include in SAN
        try:
            for ip_str in socket.gethostbyname_ex(hostname)[2]:
                try:
                    san_list.append(x509.IPAddress(ipaddress.IPv4Address(ip_str)))
                except Exception:
                    pass
        except Exception as e:
            logger.warning("Could not resolve all local host IPs for SAN: %s", e)

        subject = issuer = x509.Name(
            [
                x509.NameAttribute(NameOID.COMMON_NAME, f"NEXUS Remote ({hostname})"),
                x509.NameAttribute(NameOID.ORGANIZATION_NAME, "NEXUS Agent Host"),
            ]
        )

        now = datetime.datetime.now(timezone.utc)
        cert = (
            x509.CertificateBuilder()
            .subject_name(subject)
            .issuer_name(issuer)
            .public_key(private_key.public_key())
            .serial_number(x509.random_serial_number())
            .not_valid_before(now)
            .not_valid_after(now + datetime.timedelta(days=3650))  # 10 years validity
            .add_extension(
                x509.SubjectAlternativeName(san_list),
                critical=False,
            )
            .add_extension(
                x509.BasicConstraints(ca=False, path_length=None),
                critical=True,
            )
            .sign(private_key, hashes.SHA256())
        )

        # Write private key PEM
        key_pem = private_key.private_bytes(
            encoding=serialization.Encoding.PEM,
            format=serialization.PrivateFormat.TraditionalOpenSSL,
            encryption_algorithm=serialization.NoEncryption(),
        )
        self.key_path.write_bytes(key_pem)

        # Write certificate PEM
        cert_pem = cert.public_bytes(serialization.Encoding.PEM)
        self.cert_path.write_bytes(cert_pem)

        fingerprint = compute_tls_fingerprint(cert_pem)
        logger.info("Generated new self-signed TLS certificate. Fingerprint: %s", fingerprint)

        return self.cert_path, self.key_path, fingerprint


tls_manager = TLSManager()
