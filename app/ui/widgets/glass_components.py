"""Reusable PySide6 Liquid Glass UI Components."""

from typing import List, Optional

from PySide6.QtCore import (
    QEasingCurve,
    QPointF,
    QPropertyAnimation,
    QRectF,
    Qt,
    QTimer,
    Property,
    Signal,
)
from PySide6.QtGui import (
    QColor,
    QLinearGradient,
    QPainter,
    QPainterPath,
    QPen,
    QPixmap,
    QRadialGradient,
)
from PySide6.QtWidgets import (
    QAbstractButton,
    QDialog,
    QFrame,
    QGraphicsDropShadowEffect,
    QHBoxLayout,
    QLabel,
    QProgressBar,
    QPushButton,
    QVBoxLayout,
    QWidget,
)

from app.ui.styles.glass_theme import GlassLevel, glass_theme


def _make_shadow(color_hex: Optional[str] = None, blur: int = 24, y_offset: int = 6) -> Optional[QGraphicsDropShadowEffect]:
    if glass_theme.reduced_effects or glass_theme.blur_intensity == "off":
        return None
    effect = QGraphicsDropShadowEffect()
    effect.setBlurRadius(blur if glass_theme.blur_intensity == "high" else max(8, blur // 2))
    effect.setOffset(0, y_offset)
    if color_hex:
        c = QColor(color_hex)
        c.setAlpha(45)
    else:
        c = QColor(2, 5, 13, 120) if glass_theme.palette.is_dark else QColor(15, 23, 42, 32)
    effect.setColor(c)
    return effect


class GlassBackdropWidget(QWidget):
    """Deep navy desktop backdrop with cached ambient cyan, blue, and purple lighting."""

    def __init__(self, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self._cached_pixmap: Optional[QPixmap] = None
        self._cached_size = None
        glass_theme.theme_changed.connect(self._invalidate_cache)

    def _invalidate_cache(self) -> None:
        self._cached_pixmap = None
        self.update()

    def resizeEvent(self, event) -> None:
        self._cached_pixmap = None
        super().resizeEvent(event)

    def _render_cache(self) -> None:
        w, h = max(1, self.width()), max(1, self.height())
        pm = QPixmap(w, h)
        painter = QPainter(pm)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)

        p = glass_theme.palette
        base_grad = QLinearGradient(0, 0, w * 0.4, h)
        base_grad.setColorAt(0.0, QColor(p.background_main))
        base_grad.setColorAt(0.55, QColor(p.background_secondary))
        base_grad.setColorAt(1.0, QColor(p.background_main))
        painter.fillRect(0, 0, w, h, base_grad)

        if not glass_theme.reduced_effects:
            # Top-left soft cyan ambient orb
            cyan = QColor(p.primary_accent)
            cyan.setAlphaF(0.14 if p.is_dark else 0.11)
            r1 = max(w, h) * 0.48
            g1 = QRadialGradient(QPointF(w * 0.16, h * 0.10), r1)
            g1.setColorAt(0.0, cyan)
            g1.setColorAt(1.0, Qt.GlobalColor.transparent)
            painter.fillRect(0, 0, w, h, g1)

            # Mid-right faint purple ambient orb
            purp = QColor(p.purple_accent)
            purp.setAlphaF(0.11 if p.is_dark else 0.08)
            r2 = max(w, h) * 0.42
            g2 = QRadialGradient(QPointF(w * 0.88, h * 0.34), r2)
            g2.setColorAt(0.0, purp)
            g2.setColorAt(1.0, Qt.GlobalColor.transparent)
            painter.fillRect(0, 0, w, h, g2)

            # Bottom-left subtle mint/blue refraction orb
            mint = QColor(p.secondary_accent)
            mint.setAlphaF(0.09 if p.is_dark else 0.07)
            r3 = max(w, h) * 0.44
            g3 = QRadialGradient(QPointF(w * 0.28, h * 0.88), r3)
            g3.setColorAt(0.0, mint)
            g3.setColorAt(1.0, Qt.GlobalColor.transparent)
            painter.fillRect(0, 0, w, h, g3)

        painter.end()
        self._cached_pixmap = pm
        self._cached_size = (w, h)

    def paintEvent(self, event) -> None:
        if self._cached_pixmap is None or self._cached_size != (self.width(), self.height()):
            self._render_cache()
        if self._cached_pixmap is not None:
            painter = QPainter(self)
            painter.drawPixmap(0, 0, self._cached_pixmap)
            painter.end()


class GlassCard(QFrame):
    """Frosted translucent glass container with gradient sheen, specular edge, and layered depth."""

    clicked = Signal()

    def __init__(
        self,
        level: GlassLevel = GlassLevel.STANDARD,
        radius: int = 18,
        accent_color: Optional[str] = None,
        interactive: bool = False,
        parent: Optional[QWidget] = None,
    ):
        super().__init__(parent)
        self.level = level
        self.radius = radius
        self.accent_color = accent_color
        self.interactive = interactive
        self._hovered = False
        self._pressed = False
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        if interactive:
            self.setCursor(Qt.CursorShape.PointingHandCursor)

        shadow = _make_shadow(accent_color, blur=26 if level >= GlassLevel.ELEVATED else 16, y_offset=6)
        if shadow is not None:
            self.setGraphicsEffect(shadow)

        glass_theme.theme_changed.connect(self._on_theme_changed)

    def _on_theme_changed(self) -> None:
        self.update()

    def set_accent(self, accent_color: Optional[str]) -> None:
        self.accent_color = accent_color
        self.update()

    def enterEvent(self, event) -> None:
        if self.interactive:
            self._hovered = True
            self.update()
        super().enterEvent(event)

    def leaveEvent(self, event) -> None:
        if self.interactive:
            self._hovered = False
            self._pressed = False
            self.update()
        super().leaveEvent(event)

    def mousePressEvent(self, event) -> None:
        if self.interactive and event.button() == Qt.MouseButton.LeftButton:
            self._pressed = True
            self.update()
        super().mousePressEvent(event)

    def mouseReleaseEvent(self, event) -> None:
        if self.interactive and self._pressed:
            self._pressed = False
            self.update()
            if self.rect().contains(event.position().toPoint()):
                self.clicked.emit()
        super().mouseReleaseEvent(event)

    def paintEvent(self, event) -> None:
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)

        rect = QRectF(self.rect()).adjusted(0.75, 0.75, -0.75, -0.75)
        path = QPainterPath()
        path.addRoundedRect(rect, self.radius, self.radius)
        painter.setClipPath(path)

        p = glass_theme.palette
        alpha = glass_theme.alpha_for_level(self.level)
        if self._hovered and self.interactive:
            alpha = min(0.28, alpha + 0.04)
        if self._pressed and self.interactive:
            alpha = max(0.03, alpha - 0.02)

        # Base dark/light glass body tint
        base_fill = QColor(p.background_secondary)
        base_fill.setAlphaF(0.60 if p.is_dark else 0.75)
        painter.fillPath(path, base_fill)

        # Translucent vertical glass gradient
        top_c = QColor(255, 255, 255)
        top_c.setAlphaF(min(0.32, alpha * 1.45))
        bot_c = QColor(255, 255, 255) if p.is_dark else QColor(226, 236, 248)
        bot_c.setAlphaF(max(0.02, alpha * 0.65))
        grad = QLinearGradient(rect.topLeft(), rect.bottomRight())
        grad.setColorAt(0.0, top_c)
        grad.setColorAt(1.0, bot_c)
        painter.fillPath(path, grad)

        # Subtle accent ambient corner bloom
        if self.accent_color:
            glow = QColor(self.accent_color)
            glow.setAlphaF(0.14 if p.is_dark else 0.12)
            rad = QRadialGradient(QPointF(rect.left() + rect.width() * 0.15, rect.top() + 12), rect.width() * 0.55)
            rad.setColorAt(0.0, glow)
            rad.setColorAt(1.0, Qt.GlobalColor.transparent)
            painter.fillPath(path, rad)

        # Top specular glass reflection line
        painter.setClipping(False)
        border_c = glass_theme.border_qcolor(highlight=self._hovered, accent=self.accent_color if (self._hovered or self.level >= GlassLevel.ELEVATED) else None)
        painter.setPen(QPen(border_c, 1.1))
        painter.drawRoundedRect(rect, self.radius, self.radius)

        spec = QColor(255, 255, 255)
        spec.setAlphaF(0.24 if p.is_dark else 0.70)
        painter.setPen(QPen(spec, 1.0))
        painter.drawLine(
            QPointF(rect.left() + self.radius, rect.top() + 0.5),
            QPointF(rect.right() - self.radius, rect.top() + 0.5),
        )
        painter.end()


class GlassButton(QPushButton):
    """Level-4 translucent interactive glass button supporting semantic variants."""

    def __init__(self, text: str = "", variant: str = "primary", parent: Optional[QWidget] = None):
        super().__init__(text, parent)
        self._variant = variant
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setMinimumHeight(36)
        self._apply_variant()
        glass_theme.theme_changed.connect(self._apply_variant)

    def set_variant(self, variant: str) -> None:
        self._variant = variant
        self._apply_variant()

    def _apply_variant(self) -> None:
        p = glass_theme.palette
        accent_map = {
            "primary": p.primary_accent,
            "secondary": None,
            "danger": p.error,
            "warning": p.warning,
            "success": p.success,
            "ghost": None,
        }
        accent = accent_map.get(self._variant, p.primary_accent)
        if self._variant == "ghost":
            self.setStyleSheet(
                f"QPushButton {{ background: transparent; border: 1px solid transparent; border-radius: 10px; "
                f"color: {p.text_secondary}; padding: 7px 14px; font-weight: 600; }}"
                f"QPushButton:hover {{ background: rgba(255,255,255,0.08); color: {p.text_primary}; border-color: {p.glass_border}; }}"
            )
            return
        if accent is None:
            self.setStyleSheet(
                f"QPushButton {{ background: rgba(255,255,255,0.08); border: 1px solid {p.glass_border}; border-radius: 10px; "
                f"color: {p.text_primary}; padding: 7px 15px; font-weight: 600; }}"
                f"QPushButton:hover {{ background: rgba(255,255,255,0.14); border-color: {p.glass_highlight}; }}"
                f"QPushButton:pressed {{ background: rgba(255,255,255,0.05); }}"
            )
            return

        c = QColor(accent)
        bg = f"rgba({c.red()}, {c.green()}, {c.blue()}, 0.22)"
        hover = f"rgba({c.red()}, {c.green()}, {c.blue()}, 0.36)"
        border = f"rgba({c.red()}, {c.green()}, {c.blue()}, 0.55)"
        fg = p.text_primary if self._variant != "danger" else p.error
        self.setStyleSheet(
            f"QPushButton {{ background: {bg}; border: 1px solid {border}; border-radius: 10px; "
            f"color: {fg}; padding: 7px 16px; font-weight: 600; }}"
            f"QPushButton:hover {{ background: {hover}; color: #FFFFFF; }}"
            f"QPushButton:pressed {{ background: {bg}; }}"
            f"QPushButton:disabled {{ opacity: 0.45; }}"
        )


class GlassToggle(QAbstractButton):
    """Smooth animated capsule toggle switch."""

    def __init__(self, checked: bool = False, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.setCheckable(True)
        self.setChecked(checked)
        self.setFixedSize(46, 26)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self._knob_pos = 1.0 if checked else 0.0
        self._anim = QPropertyAnimation(self, b"knobPos", self)
        self._anim.setEasingCurve(QEasingCurve.Type.OutCubic)
        self.toggled.connect(self._animate_to)

    def _get_knob_pos(self) -> float:
        return self._knob_pos

    def _set_knob_pos(self, val: float) -> None:
        self._knob_pos = val
        self.update()

    knobPos = Property(float, _get_knob_pos, _set_knob_pos)

    def _animate_to(self, checked: bool) -> None:
        ms = glass_theme.effective_anim_ms()
        target = 1.0 if checked else 0.0
        if ms == 0:
            self._set_knob_pos(target)
            return
        self._anim.stop()
        self._anim.setDuration(ms)
        self._anim.setStartValue(self._knob_pos)
        self._anim.setEndValue(target)
        self._anim.start()

    def setChecked(self, checked: bool) -> None:
        super().setChecked(checked)
        self._knob_pos = 1.0 if checked else 0.0
        self.update()

    def paintEvent(self, event) -> None:
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        p = glass_theme.palette
        rect = QRectF(self.rect()).adjusted(1, 1, -1, -1)

        if self.isChecked():
            track = QColor(p.primary_accent)
            track.setAlphaF(0.65)
            border = QColor(p.primary_accent)
        else:
            track = QColor(255, 255, 255, 26) if p.is_dark else QColor(15, 23, 42, 32)
            border = glass_theme.border_qcolor()

        painter.setBrush(track)
        painter.setPen(QPen(border, 1.0))
        painter.drawRoundedRect(rect, rect.height() / 2, rect.height() / 2)

        knob_d = rect.height() - 6
        x = rect.left() + 3 + (rect.width() - knob_d - 6) * self._knob_pos
        knob_rect = QRectF(x, rect.top() + 3, knob_d, knob_d)
        painter.setBrush(QColor("#FFFFFF"))
        painter.setPen(Qt.PenStyle.NoPen)
        painter.drawEllipse(knob_rect)
        painter.end()


class GlassStatusIndicator(QFrame):
    """Illuminated semantic status dot + translucent capsule badge."""

    def __init__(self, text: str = "OFFLINE", status_type: str = "danger", parent: Optional[QWidget] = None):
        super().__init__(parent)
        self._status_type = status_type
        self._text = text
        layout = QHBoxLayout(self)
        layout.setContentsMargins(10, 4, 10, 4)
        layout.setSpacing(6)

        self._dot = QLabel()
        self._dot.setFixedSize(8, 8)
        self._label = QLabel(text)
        layout.addWidget(self._dot)
        layout.addWidget(self._label)

        self.set_status(text, status_type)
        glass_theme.theme_changed.connect(self._restyle)

    def text(self) -> str:
        return self._text

    def setText(self, text: str) -> None:
        self._text = text
        self._label.setText(text)

    def set_status(self, text: str, status_type: str) -> None:
        self._text = text
        self._status_type = status_type
        self._label.setText(text)
        self.setProperty("class", f"pill-{status_type}")
        self._restyle()

    def _restyle(self) -> None:
        p = glass_theme.palette
        color_hex = {
            "success": p.success,
            "danger": p.error,
            "warning": p.warning,
            "info": p.primary_accent,
            "muted": p.text_muted,
        }.get(self._status_type, p.primary_accent)
        c = QColor(color_hex)
        bg = f"rgba({c.red()}, {c.green()}, {c.blue()}, 0.16)"
        border = f"rgba({c.red()}, {c.green()}, {c.blue()}, 0.42)"
        self.setStyleSheet(
            f"GlassStatusIndicator {{ background-color: {bg}; border: 1px solid {border}; border-radius: 12px; }}"
        )
        self._dot.setStyleSheet(f"background-color: {color_hex}; border-radius: 4px;")
        self._label.setStyleSheet(
            f"color: {color_hex}; font-size: 11px; font-weight: 700; letter-spacing: 0.4px; background: transparent;"
        )


class GlassChart(QWidget):
    """Lightweight anti-aliased area sparkline chart for real-time telemetry."""

    def __init__(self, accent_color: str = "#43C8FF", max_value: float = 100.0, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.accent_color = accent_color
        self.max_value = max_value
        self._values: List[float] = []
        self.setMinimumHeight(64)

    def set_values(self, values: List[float], max_value: Optional[float] = None) -> None:
        self._values = list(values[-30:])
        if max_value is not None:
            self.max_value = max(1.0, float(max_value))
        self.update()

    def push_value(self, value: float, auto_scale: bool = False) -> None:
        self._values.append(float(value))
        if len(self._values) > 30:
            self._values = self._values[-30:]
        if auto_scale and self._values:
            self.max_value = max(50.0, max(self._values) * 1.15)
        self.update()

    def paintEvent(self, event) -> None:
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        w, h = self.width(), self.height()
        rect = QRectF(2, 4, max(1, w - 4), max(1, h - 8))

        # Horizontal glass gridlines
        grid_c = QColor(255, 255, 255, 18) if glass_theme.palette.is_dark else QColor(15, 23, 42, 18)
        painter.setPen(QPen(grid_c, 1.0, Qt.PenStyle.DashLine))
        for ratio in (0.25, 0.5, 0.75):
            y = rect.top() + rect.height() * ratio
            painter.drawLine(QPointF(rect.left(), y), QPointF(rect.right(), y))

        if len(self._values) < 2:
            painter.end()
            return

        step_x = rect.width() / max(1, len(self._values) - 1)
        pts = []
        for idx, val in enumerate(self._values):
            norm = min(1.0, max(0.0, val / max(1.0, self.max_value)))
            pts.append(QPointF(rect.left() + idx * step_x, rect.bottom() - norm * rect.height()))

        line_path = QPainterPath(pts[0])
        for i in range(1, len(pts)):
            mid_x = (pts[i - 1].x() + pts[i].x()) / 2.0
            line_path.cubicTo(
                QPointF(mid_x, pts[i - 1].y()),
                QPointF(mid_x, pts[i].y()),
                pts[i],
            )

        fill_path = QPainterPath(line_path)
        fill_path.lineTo(pts[-1].x(), rect.bottom())
        fill_path.lineTo(pts[0].x(), rect.bottom())
        fill_path.closeSubpath()

        c = QColor(self.accent_color)
        fill_grad = QLinearGradient(rect.topLeft(), rect.bottomLeft())
        c_top = QColor(c)
        c_top.setAlphaF(0.32)
        c_bot = QColor(c)
        c_bot.setAlphaF(0.0)
        fill_grad.setColorAt(0.0, c_top)
        fill_grad.setColorAt(1.0, c_bot)

        painter.fillPath(fill_path, fill_grad)
        painter.setPen(QPen(c, 2.2, Qt.PenStyle.SolidLine, Qt.PenCapStyle.RoundCap))
        painter.drawPath(line_path)
        painter.end()


class GlassMetricCard(GlassCard):
    """Frosted glass telemetry metric card with optional progress bar and live sparkline."""

    def __init__(
        self,
        title: str,
        initial_value: str = "--",
        subtext: str = "",
        accent_color: str = "#43C8FF",
        show_progress: bool = False,
        show_chart: bool = False,
        parent: Optional[QWidget] = None,
    ):
        super().__init__(level=GlassLevel.STANDARD, radius=18, accent_color=accent_color, parent=parent)
        self._accent = accent_color

        layout = QVBoxLayout(self)
        layout.setContentsMargins(18, 16, 18, 16)
        layout.setSpacing(6)

        header = QHBoxLayout()
        self.title_label = QLabel(title)
        self.title_label.setStyleSheet(
            f"color: {glass_theme.palette.text_secondary}; font-size: 11px; font-weight: 700; letter-spacing: 0.7px; text-transform: uppercase; background: transparent;"
        )
        header.addWidget(self.title_label)
        header.addStretch()

        dot = QLabel()
        dot.setFixedSize(8, 8)
        dot.setStyleSheet(f"background-color: {accent_color}; border-radius: 4px;")
        header.addWidget(dot)
        layout.addLayout(header)

        self.value_label = QLabel(initial_value)
        self.value_label.setStyleSheet(
            f"color: {glass_theme.palette.text_primary}; font-size: 24px; font-weight: 700; background: transparent;"
        )
        layout.addWidget(self.value_label)

        self.subtext_label = QLabel(subtext)
        self.subtext_label.setWordWrap(True)
        self.subtext_label.setStyleSheet(
            f"color: {glass_theme.palette.text_secondary}; font-size: 12px; background: transparent;"
        )
        layout.addWidget(self.subtext_label)

        self.progress_bar: Optional[QProgressBar] = None
        if show_progress:
            bar = QProgressBar()
            bar.setRange(0, 100)
            bar.setValue(0)
            bar.setTextVisible(False)
            bar.setFixedHeight(6)
            bar.setStyleSheet(
                f"QProgressBar {{ background: rgba(255,255,255,0.08); border: none; border-radius: 3px; }}"
                f"QProgressBar::chunk {{ background: {accent_color}; border-radius: 3px; }}"
            )
            layout.addWidget(bar)
            self.progress_bar = bar

        self.chart: Optional[GlassChart] = None
        if show_chart:
            self.chart = GlassChart(accent_color=accent_color)
            self.chart.setFixedHeight(52)
            layout.addWidget(self.chart)

    def set_value(
        self,
        value: str,
        subtext: Optional[str] = None,
        progress: Optional[float] = None,
        chart_point: Optional[float] = None,
    ) -> None:
        self.value_label.setText(value)
        if subtext is not None:
            self.subtext_label.setText(subtext)
        if progress is not None and self.progress_bar is not None:
            self.progress_bar.setValue(max(0, min(100, int(round(progress)))))
        if chart_point is not None and self.chart is not None:
            self.chart.push_value(chart_point)


class GlassSessionCard(GlassCard):
    """Floating glass card representing an active or paired mobile controller."""

    disconnect_clicked = Signal(str)
    revoke_clicked = Signal(str)

    def __init__(self, session_data: dict, is_active: bool = True, parent: Optional[QWidget] = None):
        p = glass_theme.palette
        accent = p.success if is_active else p.primary_accent
        super().__init__(level=GlassLevel.STANDARD, radius=16, accent_color=accent, parent=parent)
        self.session_id = session_data.get("session_id", "")
        self.device_id = session_data.get("device_id", "")

        row = QHBoxLayout(self)
        row.setContentsMargins(16, 12, 16, 12)
        row.setSpacing(12)

        info = QVBoxLayout()
        info.setSpacing(3)
        name = session_data.get("device_name", "Mobile Device")
        ip = session_data.get("client_ip", "--")
        conn_type = session_data.get("connection_type", "Local Wi-Fi (LAN)")
        duration = session_data.get("duration_text", "Active")

        title = QLabel(f"{name}")
        title.setStyleSheet(f"font-size: 14px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        meta = QLabel(f"{ip}  •  {conn_type}  •  {duration}")
        meta.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        perms = ", ".join(session_data.get("permissions", [])) or "No scopes"
        perm_lbl = QLabel(f"Scopes: {perms}")
        perm_lbl.setStyleSheet(f"font-size: 11px; color: {p.text_muted}; background: transparent;")
        info.addWidget(title)
        info.addWidget(meta)
        info.addWidget(perm_lbl)
        row.addLayout(info, 1)

        pill = GlassStatusIndicator(
            "AUTHENTICATED" if is_active else "PAIRED IDLE",
            "success" if is_active else "info",
        )
        row.addWidget(pill)

        if is_active and self.session_id:
            disc_btn = GlassButton("Disconnect", variant="secondary")
            disc_btn.clicked.connect(lambda: self.disconnect_clicked.emit(self.session_id))
            row.addWidget(disc_btn)

        if self.device_id:
            rev_btn = GlassButton("Revoke", variant="danger")
            rev_btn.clicked.connect(lambda: self.revoke_clicked.emit(self.device_id))
            row.addWidget(rev_btn)


class GlassNotification(GlassCard):
    """Floating translucent toast notification embedded cleanly inside MainWindow."""

    def __init__(self, parent: Optional[QWidget] = None):
        super().__init__(level=GlassLevel.ELEVATED, radius=14, accent_color=glass_theme.palette.primary_accent, parent=parent)
        self.setVisible(False)
        self.setFixedWidth(340)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(14, 10, 14, 10)
        layout.setSpacing(3)

        top = QHBoxLayout()
        self.title_lbl = QLabel("Notification")
        self.title_lbl.setStyleSheet(f"font-weight: 700; font-size: 13px; color: {glass_theme.palette.text_primary}; background: transparent;")
        close_btn = QPushButton("×")
        close_btn.setFixedSize(20, 20)
        close_btn.setStyleSheet("background: transparent; border: none; font-size: 15px; color: #9AAAC0;")
        close_btn.clicked.connect(self.hide)
        top.addWidget(self.title_lbl)
        top.addStretch()
        top.addWidget(close_btn)
        layout.addLayout(top)

        self.msg_lbl = QLabel("")
        self.msg_lbl.setWordWrap(True)
        self.msg_lbl.setStyleSheet(f"font-size: 12px; color: {glass_theme.palette.text_secondary}; background: transparent;")
        layout.addWidget(self.msg_lbl)

        self._hide_timer = QTimer(self)
        self._hide_timer.setSingleShot(True)
        self._hide_timer.timeout.connect(self.hide)

    def show_message(self, title: str, message: str, level: str = "info", duration_ms: int = 4200) -> None:
        p = glass_theme.palette
        accent = {
            "success": p.success,
            "warning": p.warning,
            "danger": p.error,
            "error": p.error,
        }.get(level, p.primary_accent)
        self.set_accent(accent)
        self.title_lbl.setText(title)
        self.msg_lbl.setText(message)
        self.adjustSize()
        self.show()
        self.raise_()
        self._hide_timer.start(duration_ms)


class GlassDialog(QDialog):
    """Elevated frosted glass modal dialog base."""

    def __init__(self, title: str, subtitle: str = "", parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.setWindowTitle(title)
        self.setModal(True)
        p = glass_theme.palette
        self.setStyleSheet(
            f"QDialog {{ background-color: {p.background_secondary}; color: {p.text_primary}; "
            f"border: 1px solid {p.glass_border}; border-radius: 16px; }}"
        )

        self.root_layout = QVBoxLayout(self)
        self.root_layout.setContentsMargins(22, 20, 22, 20)
        self.root_layout.setSpacing(12)

        hdr = QLabel(title)
        hdr.setStyleSheet(f"font-size: 17px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        self.root_layout.addWidget(hdr)

        if subtitle:
            sub = QLabel(subtitle)
            sub.setWordWrap(True)
            sub.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
            self.root_layout.addWidget(sub)
