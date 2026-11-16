"""Token-Bucket rate limiter for DOS prevention and input throttling."""

import time
from typing import Dict, Tuple
import threading


class TokenBucket:
    """Thread-safe token bucket for rate limiting."""

    def __init__(self, capacity: float, refill_rate_per_sec: float):
        self.capacity = capacity
        self.refill_rate = refill_rate_per_sec
        self.tokens = capacity
        self.last_update = time.monotonic()
        self.lock = threading.Lock()

    def consume(self, tokens: float = 1.0) -> bool:
        with self.lock:
            now = time.monotonic()
            elapsed = now - self.last_update
            self.last_update = now

            # Refill tokens
            self.tokens = min(self.capacity, self.tokens + elapsed * self.refill_rate)

            if self.tokens >= tokens:
                self.tokens -= tokens
                return True
            return False


class RateLimiter:
    """Tracks token buckets per client key (IP or device ID)."""

    def __init__(self, default_rate: float = 120.0, default_capacity: float = 120.0):
        self.default_rate = default_rate
        self.default_capacity = default_capacity
        self.buckets: Dict[str, TokenBucket] = {}
        self._lock = threading.Lock()

    def is_allowed(self, client_key: str, cost: float = 1.0) -> bool:
        with self._lock:
            if client_key not in self.buckets:
                self.buckets[client_key] = TokenBucket(
                    capacity=self.default_capacity,
                    refill_rate_per_sec=self.default_rate,
                )
            bucket = self.buckets[client_key]

        return bucket.consume(cost)

    def cleanup_idle_buckets(self, max_idle_seconds: float = 300.0) -> None:
        """Removes buckets that haven't been updated in max_idle_seconds."""
        now = time.monotonic()
        with self._lock:
            keys_to_delete = [
                k for k, b in self.buckets.items() if (now - b.last_update) > max_idle_seconds
            ]
            for k in keys_to_delete:
                del self.buckets[k]


rate_limiter = RateLimiter()
