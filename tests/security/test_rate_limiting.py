"""Security test for Token Bucket Rate Limiting."""

import pytest
from app.security.rate_limiter import RateLimiter


def test_rate_limiter_allows_burst_within_capacity():
    limiter = RateLimiter(default_rate=10.0, default_capacity=10.0)
    client = "client-test-1"

    # Consume all 10 tokens
    for _ in range(10):
        assert limiter.is_allowed(client) is True

    # 11th token exceeds capacity
    assert limiter.is_allowed(client) is False
