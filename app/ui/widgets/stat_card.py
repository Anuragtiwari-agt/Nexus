"""Custom Stat Card widget displaying metrics with rounded card design."""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import QFrame, QLabel, QVBoxLayout, QHBoxLayout


class StatCard(QFrame):
    """Reusable modern dark metric display card."""

    def __init__(self, title: str, initial_value: str = "--", subtext: str = "", parent=None):
        super().__init__(parent)
        self.setProperty("class", "stat-card")

        layout = QVBoxLayout(self)
        layout.setContentsMargins(16, 14, 16, 14)
        layout.setSpacing(4)

        self.title_label = QLabel(title)
        self.title_label.setProperty("class", "card-title")

        self.value_label = QLabel(initial_value)
        self.value_label.setProperty("class", "card-value")

        self.subtext_label = QLabel(subtext)
        self.subtext_label.setProperty("class", "card-subtext")

        layout.addWidget(self.title_label)
        layout.addWidget(self.value_label)
        layout.addWidget(self.subtext_label)

    def set_value(self, value: str, subtext: str | None = None) -> None:
        self.value_label.setText(value)
        if subtext is not None:
            self.subtext_label.setText(subtext)
