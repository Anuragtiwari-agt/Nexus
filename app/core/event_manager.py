"""Internal Event Manager for loosely coupled pub/sub communication across threads."""

import asyncio
from collections import defaultdict
import inspect
import logging
from typing import Any, Callable, Dict, List

logger = logging.getLogger(__name__)


class EventManager:
    """Publish/Subscribe event bus supporting both synchronous and asynchronous listeners."""

    def __init__(self):
        self._listeners: Dict[str, List[Callable[..., Any]]] = defaultdict(list)

    def subscribe(self, event_type: str, callback: Callable[..., Any]) -> None:
        if callback not in self._listeners[event_type]:
            self._listeners[event_type].append(callback)

    def unsubscribe(self, event_type: str, callback: Callable[..., Any]) -> None:
        if callback in self._listeners[event_type]:
            self._listeners[event_type].remove(callback)

    def publish(self, event_type: str, **kwargs: Any) -> None:
        """Publishes an event to all registered listeners."""
        for callback in list(self._listeners.get(event_type, [])):
            try:
                if inspect.iscoroutinefunction(callback):
                    # Schedule coroutine in the running loop if available
                    try:
                        loop = asyncio.get_running_loop()
                        loop.create_task(callback(**kwargs))
                    except RuntimeError:
                        pass
                else:
                    callback(**kwargs)
            except Exception as e:
                logger.error("Error in event listener for '%s': %s", event_type, e, exc_info=True)


event_manager = EventManager()
