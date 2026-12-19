"""System Analytics & Hardware Telemetry Monitor View."""

import psutil
from PySide6.QtCore import Qt, QTimer
from PySide6.QtWidgets import (
    QFrame,
    QGridLayout,
    QHBoxLayout,
    QHeaderView,
    QLabel,
    QProgressBar,
    QScrollArea,
    QTableWidget,
    QTableWidgetItem,
    QVBoxLayout,
    QWidget,
)

from app.core.application_state import app_state
from app.ui.styles.glass_theme import GlassLevel, glass_theme
from app.ui.widgets import GlassButton, GlassCard, GlassChart, GlassMetricCard, GlassStatusIndicator


class SystemMonitorView(QWidget):
    """Real-time hardware analytics, live sparkline charts, and Windows disk partition inspection."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self._init_ui()
        self.timer = QTimer(self)
        self.timer.timeout.connect(self.refresh_metrics)
        self.timer.start(1000)

    def _init_ui(self):
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)
        scroll = QScrollArea()
        scroll.setWidgetResizable(True)
        scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        scroll.setFrameShape(QFrame.Shape.NoFrame)

        root = QWidget()
        layout = QVBoxLayout(root)
        layout.setContentsMargins(6, 6, 10, 16)
        layout.setSpacing(14)

        p = glass_theme.palette

        # Header
        hdr = GlassCard(level=GlassLevel.ELEVATED, radius=18, accent_color=p.primary_accent)
        hl = QHBoxLayout(hdr)
        hl.setContentsMargins(18, 14, 18, 14)

        left = QVBoxLayout()
        title = QLabel("System Analytics & Hardware Telemetry")
        title.setStyleSheet(f"font-size: 20px; font-weight: 700; color: {p.text_primary}; background: transparent;")
        self.hw_subtitle = QLabel("Polling live Windows system telemetry via psutil & Win32 sensors")
        self.hw_subtitle.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        left.addWidget(title)
        left.addWidget(self.hw_subtitle)
        hl.addLayout(left, stretch=1)

        self.live_pill = GlassStatusIndicator("LIVE 1Hz TELEMETRY", "success")
        hl.addWidget(self.live_pill)
        layout.addWidget(hdr)

        # Top Sparkline Metric Cards
        top_grid = QGridLayout()
        top_grid.setSpacing(12)
        self.cpu_metric = GlassMetricCard("CPU COMPUTE LOAD", "0.0%", "Initializing...", p.primary_accent, show_progress=True, show_chart=True)
        self.ram_metric = GlassMetricCard("MEMORY UTILIZATION", "0.0%", "0 / 0 GB", p.secondary_accent, show_progress=True, show_chart=True)
        self.net_metric = GlassMetricCard("NETWORK THROUGHPUT", "0.0 KB/s", "Tx / Rx combined", p.purple_accent, show_progress=False, show_chart=True)
        top_grid.addWidget(self.cpu_metric, 0, 0)
        top_grid.addWidget(self.ram_metric, 0, 1)
        top_grid.addWidget(self.net_metric, 0, 2)
        layout.addLayout(top_grid)

        # Detailed Utilization Bars Card
        bars_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        bl = QVBoxLayout(bars_card)
        bl.setContentsMargins(18, 16, 18, 16)
        bl.setSpacing(10)

        sec_lbl = QLabel("SUBSYSTEM RESOURCE ALLOCATION")
        sec_lbl.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;"
        )
        bl.addWidget(sec_lbl)

        self.cpu_label = QLabel("CPU Utilization: 0.0%")
        self.cpu_label.setStyleSheet(f"font-size: 13px; font-weight: 600; color: {p.text_primary}; background: transparent;")
        self.cpu_bar = QProgressBar()
        self.cpu_bar.setRange(0, 100)
        bl.addWidget(self.cpu_label)
        bl.addWidget(self.cpu_bar)

        self.ram_label = QLabel("Memory (RAM): 0.0 / 0.0 GB")
        self.ram_label.setStyleSheet(f"font-size: 13px; font-weight: 600; color: {p.text_primary}; background: transparent;")
        self.ram_bar = QProgressBar()
        self.ram_bar.setRange(0, 100)
        bl.addWidget(self.ram_label)
        bl.addWidget(self.ram_bar)

        self.disk_label = QLabel("Primary System Volume: 0.0 / 0.0 GB")
        self.disk_label.setStyleSheet(f"font-size: 13px; font-weight: 600; color: {p.text_primary}; background: transparent;")
        self.disk_bar = QProgressBar()
        self.disk_bar.setRange(0, 100)
        bl.addWidget(self.disk_label)
        bl.addWidget(self.disk_bar)

        self.gpu_hw_label = QLabel("GPU / Adapter: Detecting...")
        self.gpu_hw_label.setStyleSheet(f"font-size: 12px; color: {p.text_secondary}; background: transparent;")
        bl.addWidget(self.gpu_hw_label)
        layout.addWidget(bars_card)

        # Storage Partitions Card
        disk_card = GlassCard(level=GlassLevel.STANDARD, radius=18)
        dl = QVBoxLayout(disk_card)
        dl.setContentsMargins(18, 16, 18, 16)
        dl.setSpacing(10)

        dh = QHBoxLayout()
        disk_title = QLabel("MOUNTED STORAGE VOLUMES")
        disk_title.setStyleSheet(
            f"font-size: 11px; font-weight: 700; letter-spacing: 0.9px; color: {p.text_secondary}; background: transparent;"
        )
        dh.addWidget(disk_title)
        dh.addStretch()
        rescan_btn = GlassButton("Rescan Drives", variant="secondary")
        rescan_btn.setFixedHeight(30)
        rescan_btn.clicked.connect(self.load_disk_partitions)
        dh.addWidget(rescan_btn)
        dl.addLayout(dh)

        self.disk_table = QTableWidget(0, 5)
        self.disk_table.setHorizontalHeaderLabels(["Drive / Mount", "Filesystem", "Total (GB)", "Used (GB)", "Usage %"])
        self.disk_table.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch)
        self.disk_table.verticalHeader().setVisible(False)
        self.disk_table.setAlternatingRowColors(True)
        self.disk_table.setMinimumHeight(210)
        dl.addWidget(self.disk_table)

        layout.addWidget(disk_card)
        layout.addStretch()
        scroll.setWidget(root)
        outer.addWidget(scroll)

        self.load_disk_partitions()

    def load_disk_partitions(self):
        partitions = psutil.disk_partitions(all=False)
        rows = []
        for part in partitions:
            try:
                usage = psutil.disk_usage(part.mountpoint)
                rows.append(
                    (
                        part.mountpoint,
                        part.fstype,
                        f"{usage.total / (1024**3):.1f}",
                        f"{usage.used / (1024**3):.1f}",
                        f"{usage.percent:.1f}%",
                    )
                )
            except Exception:
                continue

        self.disk_table.setRowCount(len(rows))
        for i, row in enumerate(rows):
            self.disk_table.setRowHeight(i, 36)
            for j, val in enumerate(row):
                self.disk_table.setItem(i, j, QTableWidgetItem(val))

    def refresh_metrics(self):
        snap = app_state.latest_telemetry
        self.hw_subtitle.setText(
            f"CPU: {snap.cpu_model}  •  GPU: {snap.gpu_model}  •  Adapter: {snap.net_adapter or 'Auto'}"
        )

        self.cpu_label.setText(
            f"CPU Utilization ({snap.cpu_count} cores @ {snap.cpu_freq_mhz:.0f} MHz): {snap.cpu_percent:.1f}%"
        )
        self.cpu_bar.setValue(int(snap.cpu_percent))
        self.cpu_metric.set_value(
            f"{snap.cpu_percent:.1f}%",
            f"{snap.cpu_count} logical cores • {snap.cpu_freq_mhz:.0f} MHz",
            progress=snap.cpu_percent,
            chart_point=snap.cpu_percent,
        )

        self.ram_label.setText(f"Memory (RAM): {snap.ram_used_gb:.2f} / {snap.ram_total_gb:.2f} GB ({snap.ram_percent:.1f}%)")
        self.ram_bar.setValue(int(snap.ram_percent))
        self.ram_metric.set_value(
            f"{snap.ram_percent:.1f}%",
            f"{snap.ram_used_gb:.1f} used / {snap.ram_available_gb:.1f} GB free",
            progress=snap.ram_percent,
            chart_point=snap.ram_percent,
        )

        self.disk_label.setText(
            f"Primary System Volume: {snap.disk_used_gb:.1f} / {snap.disk_total_gb:.1f} GB ({snap.disk_percent:.1f}%)"
        )
        self.disk_bar.setValue(int(snap.disk_percent))

        total_net = snap.net_sent_kbps + snap.net_recv_kbps
        self.net_metric.set_value(
            f"{total_net:.1f} KB/s",
            f"Up: {snap.net_sent_kbps:.1f} KB/s  |  Down: {snap.net_recv_kbps:.1f} KB/s",
            chart_point=min(100.0, total_net / 10.0),
        )
        self.gpu_hw_label.setText(
            f"Graphics: {snap.gpu_model}  •  Battery: "
            + (f"{snap.battery_percent:.0f}% ({'AC' if snap.battery_charging else 'Battery'})" if snap.battery_percent is not None else "AC Workstation")
        )
