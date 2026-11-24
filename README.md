# QRQuick v1.2.0 — 跨平台 QR Code 工具（即時相機 + 相片掃描開 Chrome + GitHub Gist 雲端同步）

**QRQuick v1.2.0** 支援 **Android 原生手機／摺疊機（Samsung Galaxy Z Fold 7）** 與 **Windows／Mac 桌面獨立安裝 PWA**，可直接覆蓋舊版（`v1.0.0` / `v1.1.0`）無痛升級，完整保留所有 URL 歷史紀錄。

---

## v1.2.0 新增功能

1. **即時相機掃描（Live Camera Scanner）**：
   - **Android 原生版**：採用 **CameraX + Google ML Kit** 全螢幕即時掃描，內建 **手電筒（閃光燈）開關**，掃描到網址後立即自動以 **Google Chrome (`com.android.chrome`)** 開啟並寫入歷史紀錄。
   - **桌面／行動 PWA 版**：支援 `getUserMedia` 即時開啟鏡頭掃描，辨識成功即自動關閉鏡頭並開啟網頁。
2. **GitHub Gist 跨裝置雲端雙向同步（Android ↔ 電腦 PWA）**：
   - 使用私密 Gist 檔案 `qrquick_history.json` 進行雙向智慧合併（自動保留置頂狀態、備註標題與最新時間）。
   - 首次同步無需手動建立 Gist：只要填入具備 `gist` 權限的 GitHub Token 並留空 Gist ID，App 會自動搜尋或建立私密 Gist 並記住 ID。

---

## 如何設定 GitHub Gist 雲端同步（只需 1 分鐘）

1. 登入 [GitHub Token 設定頁](https://github.com/settings/tokens)，點擊 **Generate new token (classic)**。
2. 權限只需勾選 **`gist`** 一項即可，點擊產生並複製 Token（以 `ghp_` 開頭）。
3. 在手機 App 點擊右上角 **雲端同步圖示**（或在電腦 PWA 展開「GitHub Gist 跨裝置雲端雙向同步」），貼上 Token 並點擊 **「立即雙向同步」**（Gist ID 首次可留空，系統會自動建立私密 Gist）。
4. 在另一台裝置填入相同的 Token，點擊 **「立即雙向同步」** 即可自動抓到同一份 `qrquick_history.json` 完成跨裝置同步！

---

## 免重裝覆蓋升級機制（v1.0.0 → v1.1.0 → v1.2.0）

- Android 維持相同 `applicationId`（`com.qrquick.app`），`versionCode` 已遞增至 **`3`**（`versionName = "1.2.0"`），並共用相同 `SharedPreferences` 儲存鍵值。
- 只要已在 GitHub Repository 的 **Settings → Secrets and variables → Actions** 設定好 4 個 Keystore Secrets（`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`），下載新版 `QRQuick-v1.2.0-release.apk` 直接安裝即可覆蓋升級，**免解除安裝且保留全部紀錄**。
- 桌面版 PWA 推送後會透過 `qrquick-v1.2.0-cache-v3` 自動更新，重新開啟即為最新版。
