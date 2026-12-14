# FindBack

Ứng dụng Android hỗ trợ tiếp nhận, tìm kiếm và trao trả đồ thất lạc trong trường học.

## Trạng thái
Phiên bản 3.0: ứng dụng chạy được trên điện thoại Android 8.0 trở lên, có 33 ca kiểm thử tự động (đều đạt).

## Nhóm thực hiện
- Nhóm trưởng: Nguyễn Thiện Tới – nghiệp vụ, thuật toán ghép đôi, QR, phiếu PDF, thông báo, quản lý dự án
- Thành viên: Nguyễn Khánh Hải – giao diện, điều hướng, thống kê, trợ lý
- Thành viên: Đinh Công Thái Sơn – cơ sở dữ liệu, phân quyền, màn quản trị, kiểm thử
- Môn học: Lập trình trên điện thoại di động

## Chức năng
- Đăng ký, đăng nhập và phân quyền 3 vai trò: sinh viên, nhân viên tiếp nhận, quản trị viên.
- Tiếp nhận đồ: chụp ảnh, đặc điểm, gợi ý ngăn tủ trống, tem QR.
- Sinh viên tự báo mất, theo dõi tiến trình 4 bước; tra cứu đồ đang lưu (ẩn đặc điểm).
- Ghép đôi tự động báo mất với đồ đang lưu, chấm điểm và giải thích lý do, gửi thông báo.
- Xác minh người nhận bằng điểm khớp, cảnh báo gian lận, ký tay và xuất phiếu bàn giao PDF.
- Quản trị: tài khoản, nhật ký thao tác, xem cơ sở dữ liệu; thống kê, bản đồ nhiệt, sơ đồ tủ.

## Công nghệ
Kotlin, Jetpack Compose, Material 3, Room (SQLite), ZXing. Kiểm thử bằng JUnit, Robolectric, Roborazzi.

## Cấu trúc
- `app/` – mã nguồn ứng dụng Android (mở bằng Android Studio)
- `sql/` – cấu trúc 6 bảng, dữ liệu mẫu, các câu truy vấn
- `docs/` – đề cương đề tài, danh sách công việc ban đầu
- `README-CAI-DAT.md` – hướng dẫn cài đặt và chạy
- `TINH-NANG.md` – danh sách tính năng, tài khoản demo

## Tài liệu và tiến độ
- Đề cương: docs/FindBack_De_cuong.docx
- Trello: https://trello.com/b/xJ6Ezffb

## Chạy thử
Mở thư mục dự án bằng Android Studio, chờ Gradle Sync rồi bấm Run. Tài khoản demo: `admin / admin123`, `tiepnhan / 123456`, `sinhvien / 123456`. Chi tiết trong `README-CAI-DAT.md`.
