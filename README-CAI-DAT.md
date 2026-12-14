# FindBack 3.0 – Hướng dẫn cài đặt

Ứng dụng Android quản lý đồ thất lạc trong trường học.
Kotlin + Jetpack Compose + Material 3 + Room (SQLite). Chạy offline, không cần máy chủ.

## 1. Các thành phần của hệ thống

| Thành phần | Nằm ở đâu | Ghi chú |
|---|---|---|
| **App** (sinh viên, nhân viên tiếp nhận) | `app/src/main/java/com/findback/app/` | Một ứng dụng Android, giao diện thay đổi theo vai trò đăng nhập |
| **Admin** (quản trị viên) | `ui/AdminScreen.kt`, phân quyền trong `AppViewModel.kt` | Phân hệ quản trị nằm **trong app**: đăng nhập `admin` sẽ có tab **Quản trị** (tài khoản, nhật ký thao tác, CSDL) |
| **CSDL** | `data/FindBackDb.kt` | Room trên SQLite, file `findback.db` trên điện thoại, 6 bảng |
| **SQL** | `sql/` | `findback_schema.sql` (tạo bảng), `findback_data.sql` (dữ liệu mẫu), `findback_queries.sql` (câu truy vấn app dùng) |
| **Kiểm thử** | `app/src/test/java/com/findback/app/` | 33 test: thuật toán, CSDL, phân quyền, giao diện |

## 2. Yêu cầu

- Android Studio bản mới (hỗ trợ Android Gradle Plugin 9.3, Gradle 9.5), dùng JDK đi kèm Android Studio.
- Android SDK 36.
- Điện thoại hoặc máy ảo Android 8.0 (API 26) trở lên.
- Lần mở đầu tiên cần Internet để Gradle tải thư viện.

## 3. Mở và chạy mã nguồn

1. Giải nén file zip ra thư mục có **đường dẫn ngắn**, ví dụ `D:\FindBack`. Đường dẫn quá dài có thể làm Windows báo lỗi khi build.
2. Android Studio → **File → Open** → chọn thư mục `FindBack` (thư mục có file `settings.gradle.kts`).
3. Chờ **Gradle Sync** chạy xong. Android Studio tự tạo `local.properties` trỏ tới Android SDK.
4. Cắm điện thoại (bật **USB debugging**) hoặc mở máy ảo, bấm **Run ▶**.

## 4. Tài khoản demo

| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Quản trị viên | `admin` | `admin123` |
| Nhân viên tiếp nhận | `tiepnhan` | `123456` |
| Sinh viên (Nguyễn Minh An, SV-DEMO-01) | `sinhvien` | `123456` |

Màn đăng nhập có 3 nút **Quản trị / Nhân viên / Sinh viên** để điền nhanh.
Muốn đưa dữ liệu về ban đầu: menu ⋮ ở trang **Hồ sơ** → **Khôi phục dữ liệu demo**.

## 5. Build file cài đặt

Chạy trong tab **Terminal** của Android Studio, tại thư mục dự án:

```
gradlew assembleDebug      # APK: app/build/outputs/apk/debug/app-debug.apk
gradlew bundleRelease      # AAB: app/build/outputs/bundle/release/app-release.aab
```

Bản AAB được ký bằng khóa debug của Android Studio (đủ để nộp bài và kiểm tra).
Muốn đưa lên Google Play: **Build → Generate Signed App Bundle / APK** và tạo khóa upload riêng.

## 6. Cơ sở dữ liệu và file SQL

- **Xem CSDL thật khi app đang chạy:** Android Studio → View → Tool Windows → **App Inspection** → **Database Inspector** → chọn `findback.db`.
- **Xem bằng file SQL:** mở *DB Browser for SQLite* → New Database → tab Execute SQL, chạy lần lượt `sql/findback_schema.sql`, `sql/findback_data.sql`, rồi thử các câu trong `sql/findback_queries.sql`.
- Hai file schema và data được sinh tự động bởi `SqlExportTest` từ chính các `@Entity` Room, nên luôn khớp với app.

## 7. Chạy kiểm thử

```
gradlew testDebugUnitTest
```

Kết quả: 33 test đạt. Ảnh chụp các màn hình được tạo lại trong `app/screenshots/`, file SQL được tạo lại trong `sql/`.

## 8. Cấu trúc thư mục

```
FindBack/
├─ app/
│  ├─ build.gradle.kts
│  └─ src/
│     ├─ main/java/com/findback/app/
│     │  ├─ MainActivity.kt        điều hướng, tab theo vai trò
│     │  ├─ AppViewModel.kt        trạng thái, đăng nhập, phân quyền, nghiệp vụ
│     │  ├─ Model.kt               dữ liệu, thuật toán ghép đôi
│     │  ├─ Notifier.kt            thông báo
│     │  ├─ data/FindBackDb.kt     CSDL Room 6 bảng
│     │  └─ ui/                    các màn hình (AdminScreen.kt là phân hệ quản trị)
│     └─ test/java/com/findback/app/   33 test
├─ sql/                            schema, dữ liệu mẫu, truy vấn
├─ gradle/libs.versions.toml       phiên bản thư viện
├─ TINH-NANG.md                    danh sách tính năng, kịch bản demo
└─ README-CAI-DAT.md               file này
```

## 9. Lưu ý

- Quét QR bằng camera, thông báo đẩy, mở phiếu PDF và nhập giọng nói cần chạy trên điện thoại thật.
- Nếu Gradle Sync báo thiếu SDK: File → Settings → Languages & Frameworks → Android SDK, cài Android SDK Platform 36.
