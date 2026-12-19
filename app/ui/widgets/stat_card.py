"""Custom Stat Card widget wrapping Liquid Glass GlassMetricCard."""

from app.ui.widgets.glass_components import GlassMetricCard


class StatCard(GlassMetricCard):
    """Backward-compatible metric card inheriting Liquid Glass styling."""

    def __init__(
        self,
        title: str,
        initial_value: str = "--",
        subtext: str = "",
        accent_color: str | None = None,
        parent=None,
    ):
        super().__init__(
            title=title,
            initial_value=initial_value,
            subtext=subtext,
            accent_color=accent_color,
            parent=parent,
        )
