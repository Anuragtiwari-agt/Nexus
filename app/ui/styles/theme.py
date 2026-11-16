"""NEXUS Remote Modern Dark Design System & QSS Stylesheet."""

PRIMARY_BG = "#101722"
SECONDARY_BG = "#1B2735"
SIDEBAR_BG = "#141E2B"
CARD_BG = "#1A2433"
HOVER_BG = "#223145"
BORDER_COLOR = "#2A3B4E"

PRIMARY_ACCENT = "#38BDF8"
ACCENT_HOVER = "#0EA5E9"
SUCCESS_COLOR = "#22C55E"
WARNING_COLOR = "#F59E0B"
ERROR_COLOR = "#EF4444"

TEXT_PRIMARY = "#F8FAFC"
TEXT_SECONDARY = "#94A3B8"
TEXT_MUTED = "#64748B"

GLOBAL_STYLESHEET = f"""
QMainWindow {{
    background-color: {PRIMARY_BG};
}}

QWidget {{
    color: {TEXT_PRIMARY};
    font-family: 'Segoe UI', -apple-system, BlinkMacSystemFont, Roboto, sans-serif;
    font-size: 13px;
}}

/* Sidebar */
#SidebarWidget {{
    background-color: {SIDEBAR_BG};
    border-right: 1px solid {BORDER_COLOR};
    min-width: 220px;
    max-width: 220px;
}}

#SidebarLogo {{
    font-size: 16px;
    font-weight: 700;
    color: {PRIMARY_ACCENT};
    padding: 16px 12px;
    letter-spacing: 1px;
}}

#SidebarVersion {{
    font-size: 11px;
    color: {TEXT_MUTED};
    padding-left: 12px;
    padding-bottom: 12px;
}}

/* Navigation Buttons */
QPushButton.nav-btn {{
    text-align: left;
    padding: 10px 16px;
    border: none;
    border-radius: 6px;
    background-color: transparent;
    color: {TEXT_SECONDARY};
    font-size: 13px;
    font-weight: 500;
    margin: 2px 8px;
}}

QPushButton.nav-btn:hover {{
    background-color: {HOVER_BG};
    color: {TEXT_PRIMARY};
}}

QPushButton.nav-btn:checked {{
    background-color: #0c4a6e;
    color: {PRIMARY_ACCENT};
    font-weight: 600;
    border-left: 3px solid {PRIMARY_ACCENT};
}}

/* Content Area */
#ContentWidget {{
    background-color: {PRIMARY_BG};
}}

/* Cards */
QFrame.stat-card {{
    background-color: {CARD_BG};
    border: 1px solid {BORDER_COLOR};
    border-radius: 10px;
    padding: 16px;
}}

QFrame.stat-card:hover {{
    border-color: #3b82f6;
}}

QLabel.card-title {{
    color: {TEXT_SECONDARY};
    font-size: 12px;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.5px;
}}

QLabel.card-value {{
    color: {TEXT_PRIMARY};
    font-size: 24px;
    font-weight: 700;
    margin-top: 4px;
}}

QLabel.card-subtext {{
    color: {TEXT_MUTED};
    font-size: 11px;
    margin-top: 2px;
}}

/* Buttons */
QPushButton.primary-btn {{
    background-color: {PRIMARY_ACCENT};
    color: #0f172a;
    font-weight: 600;
    border: none;
    border-radius: 6px;
    padding: 8px 16px;
}}

QPushButton.primary-btn:hover {{
    background-color: {ACCENT_HOVER};
}}

QPushButton.danger-btn {{
    background-color: #7f1d1d;
    color: #fecaca;
    font-weight: 600;
    border: 1px solid {ERROR_COLOR};
    border-radius: 6px;
    padding: 8px 16px;
}}

QPushButton.danger-btn:hover {{
    background-color: {ERROR_COLOR};
    color: #ffffff;
}}

QPushButton.secondary-btn {{
    background-color: {SECONDARY_BG};
    color: {TEXT_PRIMARY};
    border: 1px solid {BORDER_COLOR};
    border-radius: 6px;
    padding: 8px 16px;
}}

QPushButton.secondary-btn:hover {{
    background-color: {HOVER_BG};
    border-color: #475569;
}}

/* Tables */
QTableWidget {{
    background-color: {SECONDARY_BG};
    border: 1px solid {BORDER_COLOR};
    border-radius: 8px;
    gridline-color: {BORDER_COLOR};
    color: {TEXT_PRIMARY};
    selection-background-color: #0369a1;
}}

QHeaderView::section {{
    background-color: {CARD_BG};
    color: {TEXT_SECONDARY};
    font-weight: 600;
    padding: 8px;
    border: none;
    border-bottom: 1px solid {BORDER_COLOR};
}}

/* ScrollBars */
QScrollBar:vertical {{
    background: {PRIMARY_BG};
    width: 8px;
    margin: 0px;
    border-radius: 4px;
}}

QScrollBar::handle:vertical {{
    background: #334155;
    border-radius: 4px;
    min-height: 20px;
}}

QScrollBar::handle:vertical:hover {{
    background: #475569;
}}

QScrollBar::add-line:vertical, QScrollBar::sub-line:vertical {{
    height: 0px;
}}

/* Status Pills */
QLabel.pill-success {{
    background-color: #14532d;
    color: {SUCCESS_COLOR};
    font-size: 11px;
    font-weight: 600;
    padding: 3px 8px;
    border-radius: 10px;
    border: 1px solid #166534;
}}

QLabel.pill-danger {{
    background-color: #450a0a;
    color: {ERROR_COLOR};
    font-size: 11px;
    font-weight: 600;
    padding: 3px 8px;
    border-radius: 10px;
    border: 1px solid #991b1b;
}}

QLabel.pill-warning {{
    background-color: #451a03;
    color: {WARNING_COLOR};
    font-size: 11px;
    font-weight: 600;
    padding: 3px 8px;
    border-radius: 10px;
    border: 1px solid #9a3412;
}}

QLabel.pill-info {{
    background-color: #082f49;
    color: {PRIMARY_ACCENT};
    font-size: 11px;
    font-weight: 600;
    padding: 3px 8px;
    border-radius: 10px;
    border: 1px solid #0369a1;
}}
"""
