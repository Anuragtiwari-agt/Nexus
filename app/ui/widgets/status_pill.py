"""Status indicator pill widget wrapping Liquid Glass GlassStatusIndicator."""

from app.ui.widgets.glass_components import GlassStatusIndicator


class StatusPill(GlassStatusIndicator):
    """Backward-compatible status pill inheriting Liquid Glass styling."""

    def __init__(self, text: str = "OFFLINE", status_type: str = "danger", parent=None):
        super().__init__(text=text, status_type=status_type, parent=parent)

    @property
    def label(self):
        return self._label
