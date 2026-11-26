# QRQuick v1.4.0 — 多格式 SVG/PDF 匯入 · 掃描智慧預覽 · 質感升級

**QRQuick v1.4.0** 維持相同的 `applicationId`（`com.qrquick.app`）與資料鍵值，`versionCode` 已遞增至 **`5`**；推上 GitHub 後由 GitHub Actions 自動打包成固定簽名 `QRQuick-v1.4.0-release.apk`，下載後直接安裝即可覆蓋舊版，**免重裝、不遺失任何紀錄**。

---

## v1.4.0 新增與優化亮點

1. **多格式 QR 圖片／檔案匯入解碼（含 `.svg` 與 `.pdf`）**：
   - **Android 原生版**：整合 `AndroidSVG` 與原生 `PdfRenderer`，點擊 **「匯入 .SVG / .PDF / WebP / 任何圖檔」** 即可匯入 `.svg`、`.pdf`（第一頁）、`.png`、`.jpg`、`.jfif`、`.webp`、`.bmp`、`.gif`、`.heif`，並自動為透明底 QR 補上純白背景提升辨識率。
   - **桌面 PWA 版**：支援 `.svg`、`.png`、`.jpg`、`.jfif`、`.webp`、`.bmp`、`.gif`、`.avif`、`.ico` 拖放或貼上解碼，並新增 **「下載 SVG 向量」** 匯出無損放大 QR Code。
2. **掃描後先彈出「智慧預覽卡片」確認再開啟**：
   - 掃描任何 QR Code（相片／SVG／PDF／即時相機）後，預設先彈出清晰卡片，自動辨識是 **Google Form 表單、Google 試算表／文件／簡報、YouTube 影片、Google 地圖、WhatsApp、Instagram、Facebook、GitHub、Wi-Fi 連線、電郵／電話** 還是一般網站，同時標示 **HTTPS 安全連線** 或 **非加密 HTTP 提醒**，偵測到追蹤參數還可一鍵「清理追蹤後以 Chrome 開啟」。
3. **介面外觀美化與實用化打磨**：
   - 現代漸層品牌識別與快速統計條（總紀錄／置頂／預覽模式狀態）。
   - 內建 **5 組高對比質感配色主題**（深藍黑、靛藍、森綠、暖棕、紫羅蘭）一鍵套用。

---

## 3 行指令推送至 GitHub 自動打包 v1.4.0 APK

1. 解壓縮 `QRQuick_v1.4.0_CrossPlatform.zip`，將 `QRQuick` 裡面的檔案覆蓋至你原本電腦的 `QRQuick` 資料夾（保留隱藏的 `.git`）。
2. 在該資料夾打開 PowerShell 執行：
   ```powershell
   git add .
   git commit -m "Release QRQuick v1.4.0"
   git push
   ```
3. 打開 `https://github.com/s03017664/QRQuick` → **`Actions`**，等待 `Build Signed Android APK (QRQuick)` 變成綠色勾號後，下載底部 **Artifacts** 的 **`QRQuick-v1.4.0-APK`** 直接安裝覆蓋舊版即可！
