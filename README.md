# Omnishare — Air-Gapped Optical & Acoustic Fountain Studio

**Omnishare** is an air-gapped peer-to-peer data and file transmission Android application operating over **Optical** (continuous high-FPS animated QR fountain loops) and **Acoustic** (16-MFSK audio chirps) channels using Luby Transform (LT) rateless Fountain Codes, a Hill-Climbing PID Sweet-Spot Frame-Rate Controller, IEEE 802.3 CRC32 verification, PBKDF2 AES-256-GCM authenticated encryption, and canonical SHA-256 verification.

---

## Build & Download APK from GitHub

This repository includes an automated **GitHub Actions Android APK Builder** workflow at [`.github/workflows/android-apk-builder.yml`](.github/workflows/android-apk-builder.yml).

### How to Create & Download Your APK on GitHub

1. **Push or Export to GitHub**:
   - In Google AI Studio, open the top-right menu and select **Push to GitHub** (or export the ZIP and push to your GitHub repository).
2. **Automatic Build on Push**:
   - Every push to `main` or `master` automatically triggers the **Android APK Builder (Omnishare)** workflow in the **Actions** tab of your GitHub repository.
3. **Manual One-Click Build & Release (`Run workflow`)**:
   - Go to your GitHub repository → click the **Actions** tab → select **Android APK Builder (Omnishare)** on the left sidebar.
   - Click **Run workflow**, choose **`both`**, **`debug`**, or **`release`**, optionally check **Publish APK to GitHub Releases on completion**, and click **Run workflow**.
4. **Download the Installable APK**:
   - **From Actions Artifacts**: Open the completed workflow run in the **Actions** tab and scroll down to the **Artifacts** section to download **`Omnishare-Release-Signed-APK`** or **`Omnishare-Debug-APK`**.
   - **From GitHub Releases**: If you enabled release publishing (or pushed a version tag like `v1.0.0`), go to your repository's **Releases** section to download `Omnishare-release-signed.apk` directly to your Android phone.
