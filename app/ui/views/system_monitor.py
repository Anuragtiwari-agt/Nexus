"""Detailed System Monitoring View."""

import psutil
from PySide6.QtCore import Qt, QTimer
from PySide6.QtWidgets import (
    QWidget,
    QVBoxLayout,
    QHBoxLayout,
    QGridLayout,
    QLabel,
    QTableWidget,
    QTableWidgetItem,
    QHeaderView,
    QProgressBar,
    QFrame,
)

from app.core.application_state import app_state


class SystemMonitorView(QWidget):
    """Deep-dive hardware inspection, per-core CPU, memory, and disk partitions."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self._init_ui()

        self.timer = QTimer(self)
        self.timer.timeout.connect(self.refresh_metrics)
        self.timer.start(1000)

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(16)

        title = QLabel("Hardware & Resource Monitor")
        title.setStyleSheet("font-size: 22px; font-weight: 700; color: #F8FAFC;")
        subtitle = QLabel("Real-time telemetry gathered by non-blocking background workers")
        subtitle.setStyleSheet("color: #94A3B8; font-size: 13px;")
        layout.addWidget(title)
        layout.addWidget(subtitle)

        # CPU & RAM Visual Gauges
        gauge_box = QHBoxLayout()

        # CPU Card
        cpu_frame = QFrame()
        cpu_frame.setStyleSheet("background-color: #1A2433; border: 1px solid #2A3B4E; border-radius: 8px; padding: 16px;")
        cpu_layout = QVBoxLayout(cpu_frame)
        self.cpu_title = QLabel("CPU Load: 0%")
        self.cpu_title.setStyleSheet("font-weight: 700; font-size: 14px; color: #38BDF8;")
        self.cpu_bar = QProgressBar()
        self.cpu_bar.setRange(0, 100)
        self.cpu_bar.setStyleSheet("QProgressBar { background: #1B2735; border: none; height: 12px; border-radius: 6px; } QProgressBar::chunk { background: #38BDF8; border-radius: 6px; }")
        cpu_layout.addWidget(self.cpu_title)
        cpu_layout.addWidget(self.cpu_bar)
        gauge_box.addWidget(cpu_frame)

        # RAM Card
        ram_frame = QFrame()
        ram_frame.setStyleSheet("background-color: #1A2433; border: 1px solid #2A3B4E; border-radius: 8px; padding: 16px;")
        ram_layout = QVBoxLayout(ram_frame)
        self.ram_title = QLabel("Memory Usage: 0%")
        self.ram_title.setStyleSheet("font-weight: 700; font-size: 14px; color: #22C55E;")
        self.ram_bar = QProgressBar()
        self.ram_bar.setRange(0, 100)
        self.ram_bar.setStyleSheet("QProgressBar { background: #1B2735; border: none; height: 12px; border-radius: 6px; } QProgressBar::chunk { background: #22C55E; border-radius: 6px; }")
        ram_layout.addWidget(self.ram_title)
        ram_layout.addWidget(self.ram_bar)
        gauge_box.addWidget(ram_frame)

        layout.addLayout(gauge_box)

        # Disk Partitions Table
        disk_label = QLabel("Storage Drives & Mounted Partitions")
        disk_label.setStyleSheet("font-weight: 600; color: #F8FAFC; margin-top: 10px;")
        layout.addWidget(disk_label)

        self.disk_table = QTableWidget()
        self.disk_table.setColumnCount(5)
        self.disk_table.setHorizontalHeaderLabels([
            "Device / Mount",
            "File System",
            "Total Space",
            "Used Space",
            "Utilization",
        ])
        self.disk_table.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch)
        self.disk_table.verticalHeader().setVisible(False)
        layout.addWidget(self.disk_table)

        self.load_disk_partitions()

    def load_disk_partitions(self):
        try:
            parts = psutil.disk_partitions(all=False)
            self.disk_table.setRowCount(len(parts))
            for row, p in enumerate(parts):
                self.disk_table.setItem(row, 0, QTableWidgetItem(p.mountpoint))
                self.disk_table.setItem(row, 1, QTableWidgetItem(p.fstype))
                try:
                    usage = psutil.disk_usage(p.mountpoint)
                    total_gb = f"{usage.total / (1024**3):.1f} GB"
                    used_gb = f"{usage.used / (1024**3):.1f} GB"
                    pct = f"{usage.percent}%"
                except Exception:
                    total_gb = used_gb = pct = "--"
                self.disk_table.setItem(row, 2, QTableWidgetItem(total_gb))
                self.disk_table.setItem(row, 3, QTableWidgetItem(used_gb))
                self.disk_table.setItem(row, 4, QTableWidgetItem(pct))
        except Exception:
            pass

    def refresh_metrics(self):
        data = app_state.get_telemetry_dict()
        cpu_val = int(data["cpu_percent"])
        self.cpu_title.setText(f"CPU Load: {cpu_val}% ({data['cpu_count']} Cores)")
        self.cpu_bar.setValue(cpu_val)

        ram_val = int(data["ram_percent"])
        self.ram_title.setText(f"Memory Usage: {ram_val}% ({data['ram_used_gb']} / {data['ram_total_gb']} GB)")
        self.ram_bar.setValue(ram_val)
