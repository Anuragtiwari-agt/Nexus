"""Status indicator pill widget."""

from PySide6.QtWidgets import QLabel


class StatusPill(QLabel):
    """Visual status pill badge (e.g. Online, Offline, Pending, Secure)."""

    def __init__(self, text: str = "OFFLINE", status_type: str = "danger", parent=None):
        super().__init__(text, parent)
        self.set_status(text, status_type)

    def set_status(self, text: str, status_type: str) -> None:
        """status_type can be 'success', 'danger', 'warning', 'info'."""
        self.setText(text)
        self.setProperty("class", f"pill-{status_type}")
        # Force Qt stylesheet re-evaluation
        self.style().unpolish(self)
        self.style().polish(self)
