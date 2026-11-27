# QRQuick v1.5.0 — 截圖直接貼上即變網址（免存檔）· 多格式匯入 · 智慧預覽

**QRQuick v1.5.0** 維持相同的 `applicationId`（`com.qrquick.app`），`versionCode` 已遞增至 **`6`**，推上 GitHub 後即可自動打包覆蓋舊版 APK 免重裝，並自動更新電腦桌面版 PWA。

---

## v1.5.0 核心新亮點：免存檔「貼上截圖即掃描」

- **電腦桌面版（PWA）**：
  - 用 **F7 截圖工具 / `Win + Shift + S` / `PrintScreen` / 網頁右鍵複製圖片** 擷取畫面上的 QR Code 後，**完全不用開小畫家存檔、不用找檔案路徑**！
  - 直接在 QRQuick 點擊頂部大按鈕 **「📋 直接貼上截圖即變網址」**，或隨時按 **`Ctrl + V`**，立即自動辨識 QR Code 並彈出智慧預覽卡片顯示網址、類型與開啟按鈕。
  - 同時支援直接貼上圖片（PNG/JPG/BMP/WebP）、網頁複製的 `<img>` 以及原始 `<svg>` 程式碼。
- **Android 原生版**：
  - 新增 **「📋 直接貼上剪貼簿圖片掃描（免存檔）」** 主按鈕，支援 Samsung 截圖剪貼簿、瀏覽器長按「複製圖片」及 SVG 文字一鍵貼上辨識。

---

## 3 行指令更新至 v1.5.0

1. 解壓縮 `QRQuick_v1.5.0_CrossPlatform.zip`，將 `QRQuick` 內的 `.github`、`android`、`web`、`README.md` 複製並覆蓋進你電腦的 `G:\我的雲端硬碟\_Z drive\_AI project_2026\要去github上載\QRQuick`（保留隱藏的 `.git`）。
2. 在 PowerShell 執行：
   ```powershell
   cd "G:\我的雲端硬碟\_Z drive\_AI project_2026\要去github上載\QRQuick"
   git add .
   git commit -m "Update to QRQuick v1.5.0"
   git push
   ```
3. 前往 GitHub **`Actions`** 下載 `QRQuick-v1.5.0-APK` 直接安裝覆蓋手機舊版；電腦版 PWA 重新開啟（或按 `Ctrl + F5`）即自動更新至 **v1.5.0**。
