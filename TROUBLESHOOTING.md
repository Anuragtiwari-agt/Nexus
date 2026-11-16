# NEXUS Remote — Troubleshooting & Diagnostic Guide
**Version:** 1.0.0  

---

## 1. Frequently Encountered Issues & Solutions

### Issue 1: Mobile App Cannot Discover or Connect to Desktop Agent
* **Symptom:** Mobile app shows "Agent not found" or connection timed out.
* **Diagnosis:**
  1. Verify both the Windows PC and the Android mobile phone are connected to the same Wi-Fi network/subnet (ensure client isolation is disabled on your Wi-Fi router).
  2. Verify that the agent server is running (dashboard displays `SERVER ONLINE`).
  3. Check Windows Defender Firewall: Ensure TCP port **8443** is allowed for Private Networks.
  4. Test basic reachability from your phone's browser: navigate to `https://<PC_IP>:8443/api/v1/discovery/info`. If reachable, you will see a JSON response.

### Issue 2: "Pairing token has expired" Message
* **Symptom:** Mobile phone scans QR code, but receives an error stating the token is expired.
* **Diagnosis:**
  - Pairing QR codes and PINs have an intentional 180-second security time-to-live (TTL).
  - On the desktop dashboard, navigate to **Device Pairing** and click **Refresh QR Code** to generate a fresh token.

### Issue 3: Remote Mouse Pointer Cannot Click Administrative or UAC Prompts
* **Symptom:** Mouse moves, but cannot click buttons inside an administrative installer or UAC elevation prompt.
* **Diagnosis:**
  - This is an intentional security boundary enforced by Windows UIPI (User Interface Privilege Isolation). Standard user processes are strictly prohibited by Windows from injecting synthetic inputs into High Integrity or Secure Desktop surfaces.
  - To interact with administrative tools, the user must physically approve the prompt at the PC.

### Issue 4: "Access denied: Path is outside permitted directories"
* **Symptom:** File manager in mobile app cannot browse a specific folder.
* **Diagnosis:**
  - NEXUS Remote enforces a strict filesystem sandbox.
  - On the desktop agent, open **File Manager** and click **+ Add Permitted Folder** to explicitly whitelist the desired directory.

---

## 2. Log File Locations

Application and audit logs are saved at:
* **Database & Config:** `%LOCALAPPDATA%\NEXUSRemote\data\nexus_remote.db`
* **Log Directory:** `%LOCALAPPDATA%\NEXUSRemote\data\logs\`
* **Certificates:** `%LOCALAPPDATA%\NEXUSRemote\data\certificates\`

You can view real-time audit logs directly in the desktop application under the **Activity Logs** tab.
