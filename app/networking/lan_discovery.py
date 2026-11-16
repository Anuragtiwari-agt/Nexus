"""mDNS / ZeroConf Local Area Network Discovery Advertiser."""

import logging
import socket
from typing import Optional
from zeroconf import IPVersion, ServiceInfo, Zeroconf

from app.config import settings
from app.security.pairing import get_local_lan_ip
from app.security.tls import tls_manager

logger = logging.getLogger(__name__)


class LanDiscoveryService:
    """Advertises NEXUS Remote service on the local subnet via mDNS."""

    SERVICE_TYPE = "_nexus-remote._tcp.local."

    def __init__(self, port: int | None = None):
        self.port = port or settings.port
        self.zeroconf: Optional[Zeroconf] = None
        self.service_info: Optional[ServiceInfo] = None
        self.is_advertising: bool = False

    def start(self) -> bool:
        """Publishes the mDNS service."""
        if self.is_advertising:
            return True

        try:
            lan_ip = get_local_lan_ip()
            hostname = socket.gethostname()
            _, _, fingerprint = tls_manager.get_or_create_certificate()

            desc = {
                "version": settings.version,
                "protocol": settings.protocol_version,
                "tls_fingerprint": fingerprint,
                "hostname": hostname,
            }

            self.zeroconf = Zeroconf(ip_version=IPVersion.V4Only)
            self.service_info = ServiceInfo(
                type_=self.SERVICE_TYPE,
                name=f"{hostname}.{self.SERVICE_TYPE}",
                addresses=[socket.inet_aton(lan_ip)],
                port=self.port,
                properties=desc,
                server=f"{hostname}.local.",
            )

            self.zeroconf.register_service(self.service_info)
            self.is_advertising = True
            logger.info("mDNS discovery broadcast active: %s on %s:%d", self.SERVICE_TYPE, lan_ip, self.port)
            return True
        except Exception as e:
            logger.warning("Failed to start mDNS LAN discovery (non-critical): %s", e)
            self.stop()
            return False

    def stop(self) -> None:
        """Unregisters the service and closes Zeroconf."""
        if self.zeroconf and self.service_info:
            try:
                self.zeroconf.unregister_service(self.service_info)
                self.zeroconf.close()
                logger.info("mDNS discovery unregistered.")
            except Exception as e:
                logger.error("Error shutting down Zeroconf: %s", e)
            finally:
                self.zeroconf = None
                self.service_info = None
                self.is_advertising = False


lan_discovery = LanDiscoveryService()
