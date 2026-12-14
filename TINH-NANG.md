# FindBack 3.0 – Quản lý đồ thất lạc trong trường học

Ứng dụng Android (Kotlin + Jetpack Compose + Material 3 + Room/SQLite) dựng từ thiết kế Figma *FindBack – Thiết kế màn hình Android*.

## Tài khoản demo
| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Quản trị viên | `admin` | `admin123` |
| Nhân viên tiếp nhận | `tiepnhan` | `123456` |
| Sinh viên (Nguyễn Minh An, SV-DEMO-01) | `sinhvien` | `123456` |

Màn đăng nhập có sẵn 3 nút **Quản trị / Nhân viên / Sinh viên** để điền nhanh. Sinh viên mới có thể tự **Đăng ký**.

## Ba vai trò
| Vai trò | Thanh điều hướng | Làm được gì |
|---|---|---|
| Sinh viên | Đồ của tôi · Tìm đồ · Tài khoản | Tự báo mất, theo dõi tiến trình 4 bước (Đã gửi → Đang đối chiếu → Có thể đã tìm thấy → Đã nhận lại), xem đồ đang lưu giữ nhưng **bị ẩn đặc điểm & vị trí** để chống nhận nhầm |
| Nhân viên tiếp nhận | Hồ sơ · Tra cứu · Báo mất · Tủ · Thống kê | Toàn bộ nghiệp vụ: tiếp nhận, ghép đôi, xác minh, ký nhận, phiếu PDF |
| Quản trị viên | Hồ sơ · Tra cứu · Báo mất · Thống kê · Quản trị | Thêm/khóa tài khoản, đặt lại mật khẩu, xem **nhật ký thao tác** của từng người, xem cấu trúc CSDL và kết quả truy vấn SQL |

## Cơ sở dữ liệu (Room trên SQLite, file `findback.db`)
| Bảng | Nội dung | Ràng buộc |
|---|---|---|
| `users` | tài khoản, vai trò, mật khẩu **băm SHA-256** | khóa chính `username` |
| `items` | hồ sơ đồ thất lạc | chỉ mục `status`, `storage` |
| `item_logs` | nhật ký xử lý từng hồ sơ, ghi cả người thao tác | khóa ngoại → `items`, **xóa dây chuyền** |
| `claims` | yêu cầu nhận đồ (chấp nhận/từ chối, điểm khớp, nhân viên xử lý) | khóa ngoại → `items` |
| `lost_reports` | báo mất (nhân viên ghi hoặc sinh viên tự gửi) | chỉ mục `student_id` |
| `audit_log` | nhật ký thao tác: đăng nhập, tiếp nhận, bàn giao, khóa tài khoản… | chỉ mục `time`, `username` |

- Ghi hồ sơ + nhật ký trong **một giao dịch** (`@Transaction`) nên không bao giờ lệch nhau.
- Màn Quản trị đọc nhật ký và thống kê bằng **Flow** của Room, tự cập nhật khi dữ liệu đổi.
- Lần đầu chạy bản 3.0, dữ liệu JSON của bản 2.0 được **tự chuyển sang CSDL** và giữ phiên đăng nhập cũ.

## Tính năng nghiệp vụ
1. **Báo mất + ghép đôi tự động** – so mô tả, loại đồ, nơi mất và thời gian, chấm điểm % kèm lý do.
2. **Thông báo đẩy** khi món mới tiếp nhận khớp với một báo mất đang mở.
3. **Xác minh điền sẵn** từ gợi ý ghép đôi; bàn giao xong báo mất tự đóng.
4. **Điểm khớp khi xác minh** (70% đặc điểm + 30% nơi mất), dưới 40% không cho bàn giao.
5. **Cảnh báo gian lận** với MSSV từng bị từ chối.
6. **Trợ lý FindBack** hỏi đáp tiếng Việt offline, có nhập giọng nói.
7. **Tem QR thật** (ZXing) + **quét QR** mở hồ sơ.
8. **Chữ ký tay** và **phiếu bàn giao PDF** A5.
9. **Sơ đồ tủ**, gợi ý ngăn trống, cảnh báo hồ sơ trùng, thời hạn lưu 30 ngày.
10. **Thống kê** theo tháng, **bản đồ nhiệt khuôn viên**, xuất CSV, chế độ tối.

## Kịch bản demo gợi ý (4 phút)
1. Đăng nhập **Sinh viên** → thấy “Có thể đã tìm thấy đồ của bạn!”, tiến trình báo mất BM-005 ở bước 3. Tab **Tìm đồ** chỉ hiện tên/nơi/ngày. Đăng xuất.
2. Đăng nhập **Nhân viên** → tab **Báo mất** → BM-005 ↔ FB-026 khớp ~88% → **Xác minh ngay** → tích đối chiếu → ký → **Xem phiếu PDF**.
3. Đăng nhập lại **Sinh viên** → BM-005 chuyển sang “Đã nhận lại”.
4. Đăng nhập **Quản trị** → tab **Quản trị**: danh sách tài khoản (khóa thử 1 tài khoản), **Nhật ký** thấy đủ các thao tác vừa làm, **CSDL** thấy 6 bảng và câu SQL.

## Kiểm thử (33 test, chạy `gradlew testDebugUnitTest`)
- `MatchTest` – thuật toán ghép đôi và chấm điểm.
- `DatabaseTest` – tạo dữ liệu mẫu, mật khẩu băm, xóa dây chuyền, khóa tài khoản, chỉ admin tạo nhân viên, đăng ký trùng, bàn giao được lưu & ghi nhật ký, chuyển dữ liệu bản 2.0.
- `ScreenshotTest` – chụp 18 màn hình vào `app/screenshots`.
- `AppFlowTest` – chạy MainActivity thật, đăng nhập lần lượt 3 vai trò và kiểm tra đúng thanh điều hướng.
- `SqlExportTest` – kiểm tra đủ 6 bảng, xuất cấu trúc và dữ liệu mẫu ra thư mục `sql/`.
