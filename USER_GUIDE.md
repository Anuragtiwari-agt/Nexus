# NEXUS Remote — User Guide & Manual
**Version:** 1.0.0  
**Host Application:** Windows Desktop Agent  

---

## 1. Getting Started

When NEXUS Remote is launched, it displays the main system dashboard with live CPU, RAM, Disk, and Network telemetry.

### Starting and Stopping Remote Access
* **Start Remote Access:** Click the blue **Start Remote Access** button on the dashboard header. The status pill changes from `SERVER STOPPED` to `SERVER ONLINE`.
* **Stop Remote Access:** Click the red **Stop Remote Access** button. The server halts and closes all open mobile client sessions.
* **Emergency Cutoff:** If at any point you wish to instantly suspend remote mouse/keyboard control from your phone, click **Emergency Cutoff** on the dashboard or select it from the System Tray menu.

---

## 2. Pairing a Mobile Device

To connect a new phone or tablet:
1. Open the **Device Pairing** tab from the left sidebar.
2. A temporary **QR Code** and a **6-Digit PIN** will be displayed on screen.
3. On your mobile phone running NEXUS Mobile, open the pairing scanner and point the camera at the QR code, or enter the 6-digit PIN manually.
4. When the mobile app requests authorization, an approval banner will appear on your desktop showing:
   - Device Name (e.g., `Pixel 8 Pro`)
   - Client IP Address (e.g., `192.168.1.45`)
   - Unique Device Fingerprint
5. Click **Approve** on your desktop screen to grant permanent authorization.
6. The phone is now authorized and securely paired!

---

## 3. Managing Paired Devices

Open the **Device Management** tab to view all authorized devices:
* **Permissions:** Click the **Permissions** button next to any device to customize which modules it can access (e.g., enable Media and Files, but disable Power Management or Screen Capture).
* **Revoke / Block:** Click **Revoke** to immediately terminate the device's access. The device will be blocked from sending any further commands.
* **Unblock:** Click **Unblock** to restore access.

---

## 4. Whitelisting Folders in File Manager

By default, NEXUS Remote enforces a strict sandbox to protect your private system files. Remote mobile clients cannot browse your entire drive.
1. Open the **File Manager** tab.
2. Click **+ Add Permitted Folder**.
3. Select a folder you want to make accessible (e.g., `D:\Media`, `C:\Users\You\Documents`).
4. You can mark folders as **Read Only** if you wish to prevent mobile uploads or file deletions.

---

## 5. System Tray Operations

When you close the main window by clicking the **X** button, NEXUS Remote remains running in the background inside the Windows notification area (System Tray).
* **Double-Click Icon:** Restores the main dashboard window.
* **Right-Click Icon:** Opens the quick access menu:
  - Open Dashboard
  - Start / Stop Remote Access
  - Toggle Emergency Cutoff
  - Settings
  - Exit Application (Cleanly terminates the agent and server)
