# NEXUS Remote — Installation & Deployment Guide
**Target Platform:** Windows 10 & Windows 11 (64-bit)  
**Version:** 1.0.0  

---

## 1. System Requirements

* **Operating System:** Windows 10 (64-bit, Build 19041 or higher) or Windows 11
* **Memory:** Minimum 4 GB RAM (8 GB recommended)
* **Storage:** 250 MB free disk space for application binaries and logs
* **Network:** Standard 802.11 Wi-Fi or Ethernet local area network (LAN)

---

## 2. Option A: Standard Production Installation (Inno Setup Installer)

1. Download `NEXUS_Remote_Setup_v1.0.0.exe` from the official release assets.
2. Double-click the installer. Standard user privileges are sufficient (does not require Administrator rights).
3. Select desired installation preferences:
   - Create Start Menu shortcut (Default: Yes)
   - Create Desktop shortcut (Optional)
   - Launch in system tray on Windows startup (Optional)
4. Click **Install**.
5. Once installation completes, click **Launch NEXUS Remote**.
6. The application launches and places its accent icon in the Windows notification area (System Tray).

---

## 3. Option B: Portable Standalone Executable

1. Extract the `dist/NEXUSRemote` folder to your preferred directory (e.g., `C:\Tools\NEXUSRemote`).
2. Run `NEXUSRemote.exe`.
3. To start minimized directly to the system tray, pass the `--minimized` argument:
   ```cmd
   NEXUSRemote.exe --minimized
   ```

---

## 4. Option C: Developer / Source Installation

For developers building from the Python source repository:

```powershell
# 1. Create a clean virtual environment
python -m venv .venv

# 2. Activate virtual environment
.\.venv\Scripts\Activate.ps1

# 3. Install pinned dependencies
pip install -r requirements.txt

# 4. Run the desktop agent
python app\main.py
```

---

## 5. Firewall Configuration

When NEXUS Remote starts its local communication server for the first time, Windows Defender Firewall may display an alert:
- **Alert:** "Windows Defender Firewall has blocked some features of this app"
- **Action:** Check **Private networks, such as my home or work network**, and click **Allow access**.
- **Port:** The default port is **8443** (HTTPS/WSS).
- To change the port, open **Settings** inside the dashboard or pass `--port <number>` on startup.
