# LeicaMod — Android Camera (Xiaomi Ultra Vibe · LUT · Leica EXIF Frame)

Ứng dụng camera Android viết bằng **Kotlin + Jetpack Compose + CameraX / Camera2Interop + OpenGL ES 2.0**, mô phỏng giao diện nhiếp ảnh tối giản phong cách **Xiaomi Ultra**, tích hợp chế độ chỉnh tay **Pro**, bộ xử lý màu **3D LUT (`.cube`)** đồng nhất giữa khung ngắm và ảnh xuất, cùng tính năng **tự động đóng khung Leica kèm thông số chụp EXIF thực tế**.

- **Repository:** https://github.com/huyle85/Leica-mod.git
- **Package ID:** `com.leicamod.camera` (Debug suffix `.debug`)
- **Nền tảng:** Android 8.0+ (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`)
- **Phiên bản:** `1.0.0` (`versionCode = 1`)

---

## Tính năng chính

### 1. Giao diện Xiaomi Ultra & Font chữ số đều (`tnum`)
- **Dark theme tối giản:** Nền đen tuyền (`#000000` / `#0B0B0D`), các thanh điều khiển bán trong suốt và điểm nhấn đỏ Leica (`#E53935`).
- **Font Inter nhúng sẵn (`res/font/`):** Áp dụng `fontFeatureSettings = "tnum"` (tabular numerals) cho toàn bộ chỉ số EV, ISO, tốc độ màn trập, tiêu cự, tỷ lệ khung hình, phần trăm LUT và thông số EXIF để số liệu không bị giật ngang khi thay đổi liên tục.
- **Bố cục máy ảnh gọn gàng:**
  - Thanh trên: Flash, tỷ lệ (`4:3`, `16:9`, `FULL`), nút mở nhanh `(v)` (bật/tắt lưới 1/3, âm thanh chụp, đổi viền khung Leica Trắng/Đen), Cài đặt và nút đóng khung `[LEICA]`.
  - Khung ngắm trung tâm tích hợp nút LUT 3 vòng tròn nổi ở góc dưới trái, dải zoom (`0.6`, `1x`, `2`, `3`, `5`, `10`), lấy nét chạm (`tap-to-focus`), và hiệu ứng/âm thanh màn trập khi chụp.
  - Thanh chuyển 2 chế độ chụp cốt lõi: **Ảnh** và **Chuyên nghiệp** (phong cách thanh công cụ Pro `↺ · EV · S Ⓐ · ISO Ⓐ · WB Ⓐ · F`; bảng LUT màu hoạt động xuyên suốt trong cả hai chế độ).

### 2. Luồng Camera thực tế, Chụp thường & Chế độ Pro
- **CameraX + Camera2Interop (`LeicaCameraController`):**
  - Hiển thị preview trực tiếp, xin quyền `CAMERA` sạch sẽ, lưu ảnh vào `Pictures/LeicaMod/` qua `MediaStore` (hỗ trợ Scoped Storage Android 10+ và fallback Android 8–9).
  - Đọc `CameraCharacteristics` để phát hiện dải zoom/ống kính khả dụng, khẩu độ, dải ISO, dải tốc độ màn trập, khoảng bù sáng EV và khoảng lấy nét tối thiểu.
  - Đọc `TotalCaptureResult` theo thời gian thực để cập nhật tiêu cự quy đổi mm, khẩu độ, tốc độ, ISO lên HUD.
- **Chế độ Pro (`ProControlsBar`):**
  - Tinh chỉnh từng thông số độc lập qua thanh trượt đơn gọn: **EV**, **S** (tốc độ màn trập lên tới **30s**, tự thích ứng theo giới hạn HAL phần cứng), **ISO**, **WB** (nhiệt độ màu Kelvin 2600K–7500K), **F** (lấy nét tay MF).
  - Có nút **AUTO** cho từng thông số và nút **RST** để đặt lại nhanh toàn bộ chế độ Pro.

### 3. Hệ thống 3D LUT `.cube` & Tinh chỉnh đa tầng
- **11 preset `.cube` (17×17×17) đậm chất màu trong `app/src/main/assets/luts/`:**
  - `Original` (giữ nguyên bản)
  - **Bộ Leica:** `Leica Authentic` (`leica_authentic.cube`), `Leica Vivid` (`leica_vivid.cube`)
  - **Bộ 4 mùa:** `Xuân · Spring` (`spring_bloom.cube`), `Hè · Summer` (`summer_sun.cube`), `Thu · Autumn` (`autumn_gold.cube`), `Đông · Winter` (`winter_chill.cube`)
  - **Phim & Điện ảnh:** `Hoàng hôn` (`warm_dusk.cube`), `Cyber Teal` (`cyber_teal.cube`), `Film Classic` (`film_classic.cube`)
  - **Đen trắng:** `Noir B&W` (`noir_contrast.cube`), `Mono Soft` (`mono_soft.cube`)
- **Pipeline đồng nhất Preview ↔ Xuất ảnh:**
  - `GlLutCameraView` chạy OpenGL ES 2.0 `samplerExternalOES` + 2D LUT atlas (`289×17`) theo thời gian thực trên khung ngắm.
  - `BitmapLutProcessor` dùng chung công thức shader GLSL qua EGL PBuffer (`GL_TEXTURE_2D`) để áp màu lên ảnh chụp độ phân giải đầy đủ (tự động fallback sang `ColorGradeMath.processBitmapCpu` nếu vượt giới hạn texture của GPU).
- **Thanh tinh chỉnh đè trên LUT (`LutControlsBar`):**
  - Chỉ mở **1 thanh trượt tại một thời điểm** để không che khuất chủ thể: `Cường độ LUT (0–100%)`, `Sáng`, `Tương phản`, `Vùng sáng (Highlights)`, `Vùng tối (Shadows)`, `Độ ấm (Warmth)`, `Độ bão hòa (Saturation)`, kèm nút **Reset**.

### 4. Khung ảnh Leica tự động kèm EXIF & Tùy chọn lưu
- **Trích xuất thông số thực tế (`ExifMetadataExtractor`):**
  - Đọc từ `ExifInterface` (`TAG_FOCAL_LENGTH_IN_35MM_FILM`, `TAG_FOCAL_LENGTH`, `TAG_F_NUMBER` / `TAG_APERTURE_VALUE`, `TAG_EXPOSURE_TIME`, `TAG_PHOTOGRAPHIC_SENSITIVITY`, `TAG_EXPOSURE_BIAS_VALUE`, `TAG_DATETIME_ORIGINAL`) kết hợp với dữ liệu phiên chụp (`LiveCameraSessionData`) và thông số Pro đang ghi đè.
  - Tự tính tiêu cự quy đổi 35mm theo tỷ lệ zoom và cảm biến vật lý nếu EXIF thiếu tag 35mm, sau đó ghi lại metadata đầy đủ vào file JPEG xuất ra.
- **Render khung Leica (`LeicaFrameRenderer`):**
  - Hỗ trợ **bật/tắt** khung Leica ngay trên thanh trên hoặc trong Cài đặt.
  - Hỗ trợ 2 kiểu khung tối giản: **Viền Trắng (`LIGHT`)** và **Viền Đen (`DARK`)**.
  - Căn chỉnh tỷ lệ cân đối cho mọi tỷ lệ ảnh (`4:3`, `16:9`, `FULL`, dọc và ngang):
    - **Bên trái:** Nhãn máy/mod (mặc định `LEICA MOD · XIAOMI ULTRA VIBE`, tùy chỉnh được) và dòng phụ (ngày giờ chụp + tên LUT / chế độ).
    - **Bên phải:** Dấu chấm đỏ Leica + vạch chia + dải thông số kỹ thuật (`24mm  f/1.6  1/125s  ISO 100`) và dòng EV (`+0.0 EV • LEICA OPTICS`).
- **Tùy chọn lưu ảnh (`LeicaSettingsSheet` + `LeicaPreferences`):**
  - Tùy chọn **Lưu thêm bản ảnh gốc không khung** (`LEICA_CLEAN_*.jpg` song song với `LEICA_*.jpg`).
  - Xem trước mini trực tiếp trong màn Cài đặt và lưu cấu hình tự động qua `SharedPreferences`.

---

## Cấu trúc dự án

```text
Leica-mod/
├── app/src/main/
│   ├── assets/luts/                      # 11 file 3D LUT chuẩn Adobe .cube (17x17x17)
│   ├── res/font/                         # Font Inter (Regular, Medium, SemiBold, Bold)
│   └── java/com/leicamod/camera/
│       ├── MainActivity.kt
│       ├── camera/                       # CameraX + Camera2Interop, MediaStore, Orientation
│       ├── data/model/                   # State UI, Pro params, ColorAdjustmentState
│       ├── data/repository/              # LeicaPreferences (SharedPreferences)
│       ├── exif/                         # ExifMetadataExtractor
│       ├── frame/                        # LeicaFrameRenderer (Canvas + tnum)
│       ├── lut/                          # CubeLutParser, LutShaderProgram, GlLutCameraView, BitmapLutProcessor
│       └── ui/
│           ├── camera/                   # CameraViewModel, CameraScreen
│           ├── components/               # TopControlBar, ViewfinderFrame, ProControlsBar, LutControlsBar, LeicaSettingsSheet...
│           └── theme/                    # Color, Type (tnum), Theme
├── app/src/test/java/com/leicamod/camera/ # Unit tests (UI state, formatters, LUT, EXIF & frame)
├── apk/LeicaMod-v1.0.0-release.apk       # File APK cài đặt sẵn (Release, đã ký v2)
├── LICENSES/Inter-OFL.txt                # Giấy phép SIL OFL 1.1 của font Inter
├── app/build.gradle.kts                  # Cấu hình build APK debug & release + R8 + signing
└── README.md
```

---

## Nhật ký phát triển theo từng chức năng (Git)

| Thứ tự | Commit message | Nội dung chính |
|---|---|---|
| 1 | `feat(ui): build Xiaomi Ultra camera layout, custom font with tnum, and mode bar` | Khởi tạo Gradle/Compose, nhúng font Inter với `tnum`, dựng bố cục camera tối giản Xiaomi Ultra (~99%) |
| 2 | `feat(camera): integrate live viewfinder, photo capture, lens switch, and Pro controls` | Tích hợp CameraX + Camera2Interop, preview trực tiếp, lưu MediaStore, chuyển ống kính, thanh Pro EV/ISO/S/WB/MF |
| 3 | `feat(lut): add custom LUT presets, LUT strength slider, and fine-tune color adjustments` | Bộ đọc `.cube`, OpenGL ES shader đồng nhất preview/export, 6 preset LUT + thanh tinh chỉnh đa tầng + Reset |
| 4 | `feat(leica-frame): render Leica frame with EXIF specs, save options, and APK build config` | Đọc EXIF + session, render khung Leica Trắng/Đen, Cài đặt lưu ảnh gốc, cấu hình build APK & README |
| 5 | `chore(apk): publish signed release APK in apk/ and update README` | Đính kèm file cài đặt sẵn [apk/LeicaMod-v1.0.0-release.apk](apk/LeicaMod-v1.0.0-release.apk) trên repository để tải trực tiếp |

---

## Tải nhanh & Cài đặt File APK

### Tải trực tiếp từ GitHub
- **GitHub Releases (`v1.0.0`):** https://github.com/huyle85/Leica-mod/releases/tag/v1.0.0
- **Tải thẳng APK cài đặt (`LeicaMod-v1.0.0-release.apk`):** https://github.com/huyle85/Leica-mod/releases/download/v1.0.0/LeicaMod-v1.0.0-release.apk
- **Bản trong nhánh `main`:** [apk/LeicaMod-v1.0.0-release.apk](apk/LeicaMod-v1.0.0-release.apk)

### 1. Build APK thủ công bằng Gradle Wrapper

Yêu cầu: **JDK 17** và **Android SDK (API 36)** đã cấu hình trong `local.properties` (`sdk.dir=...`).

- **Build bản Debug (cài test nhanh):**
  - Windows PowerShell:
    ```powershell
    .\gradlew.bat assembleDebug
    ```
  - Linux / macOS:
    ```bash
    ./gradlew assembleDebug
    ```
  - File APK đầu ra: `app/build/outputs/apk/debug/LeicaMod-v1.0.0-debug.apk`

- **Build bản Release (đã bật R8 minify + shrinkResources):**
  - Windows PowerShell:
    ```powershell
    .\gradlew.bat assembleRelease
    ```
  - File APK đầu ra: `app/build/outputs/apk/release/LeicaMod-v1.0.0-release.apk`

- **Chạy Unit Test:**
  ```powershell
  .\gradlew.bat testDebugUnitTest
  ```

### 2. Cấu hình ký Release Keystore riêng (tuỳ chọn)

Mặc định, nếu chưa có file `keystore.properties`, Gradle sẽ ký bản `release` bằng debug keystore cục bộ để bạn có thể cài thử trực tiếp lên điện thoại ngay sau khi build. Khi phát hành bản chính thức:

1. Tạo keystore `.jks` (không commit file `.jks` hay `keystore.properties` lên Git — cả hai đã nằm trong `.gitignore`).
2. Tạo file `keystore.properties` ở thư mục gốc dự án:
   ```properties
   storeFile=path/to/your-release.jks
   storePassword=your_store_password
   keyAlias=your_key_alias
   keyPassword=your_key_password
   ```
   *(Hoặc truyền qua biến môi trường `LEICA_KEYSTORE_PATH`, `LEICA_KEYSTORE_PASSWORD`, `LEICA_KEY_ALIAS`, `LEICA_KEY_PASSWORD`.)*
3. Chạy lại `.\gradlew.bat assembleRelease`.

### 3. Cài đặt file APK lên điện thoại Android

- **Cách 1 — Cài qua ADB (từ máy tính):**
  ```powershell
  adb install -r apk\LeicaMod-v1.0.0-release.apk
  ```
  *(Hoặc dùng file build cục bộ `app\build\outputs\apk\release\LeicaMod-v1.0.0-release.apk` / `LeicaMod-v1.0.0-debug.apk`.)*

- **Cách 2 — Cài trực tiếp trên điện thoại:**
  1. Tải trực tiếp file [apk/LeicaMod-v1.0.0-release.apk](apk/LeicaMod-v1.0.0-release.apk) trên GitHub về điện thoại Android.
  2. Mở trình quản lý tệp trên Android, chạm vào file `.apk` và cho phép **Cài đặt ứng dụng không xác định** khi được hỏi.
  3. Mở **LeicaMod**, cấp quyền **Camera** và chụp thử ở 3 chế độ (`Chụp thường`, `Pro`, `LUT`) rồi kiểm tra ảnh đã gắn khung Leica trong `Pictures/LeicaMod/`.

### 4. Thông tin bản APK đã kiểm thử đóng gói gần nhất

| Phiên bản | Đường dẫn | Dung lượng | Trạng thái chữ ký |
|---|---|---|---|
| Release sẵn trên Git (`minifyEnabled = true`) | `apk/LeicaMod-v1.0.0-release.apk` | ~3.51 MB | Đã ký APK Signature Scheme v2 |
| Release build cục bộ | `app/build/outputs/apk/release/LeicaMod-v1.0.0-release.apk` | ~3.51 MB | Đã ký APK Signature Scheme v2 |
| Debug build cục bộ | `app/build/outputs/apk/debug/LeicaMod-v1.0.0-debug.apk` | ~14.32 MB | Đã ký APK Signature Scheme v2 |

---

## Giấy phép & Ghi công
- Font **Inter** được phân phối theo giấy phép **SIL Open Font License 1.1** (xem [LICENSES/Inter-OFL.txt](LICENSES/Inter-OFL.txt)).
