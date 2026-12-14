-- FindBack 3.0 - dữ liệu mẫu lúc mở app lần đầu (3 tài khoản, hồ sơ đồ, báo mất)
-- Mật khẩu đã băm SHA-256: admin/admin123, tiepnhan/123456, sinhvien/123456
-- Thời gian lưu dạng epoch milliseconds
PRAGMA foreign_keys = ON;
BEGIN TRANSACTION;

-- users
INSERT INTO `users` (`username`, `full_name`, `role`, `student_id`, `password_hash`, `active`, `created_at`) VALUES ('admin', 'Quản trị hệ thống', 'ADMIN', NULL, '67d0287498ea942f685855f767a8b5f178f77438f2b29011c9a46f46bc48998a', 1, 1797255757462);
INSERT INTO `users` (`username`, `full_name`, `role`, `student_id`, `password_hash`, `active`, `created_at`) VALUES ('tiepnhan', 'Lê Thị Thu', 'STAFF', NULL, 'ba88dc0f13996132bb488a340c25c47a3765a9d292e1013b7ba5f7435c8f41d0', 1, 1797255757462);
INSERT INTO `users` (`username`, `full_name`, `role`, `student_id`, `password_hash`, `active`, `created_at`) VALUES ('sinhvien', 'Nguyễn Minh An', 'STUDENT', 'SV-DEMO-01', 'ad5cb46befa962879b96c50d987dfd4b122a52c4a4af4a6b3224be1c832578f4', 1, 1797255757462);

-- items
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-032', 'Thẻ sinh viên', 'CARD', 'Thư viện', 1797235837466, 'Tủ B · Ngăn 01', 'Thẻ có ảnh, tên Trần Thu H., khoa Kinh tế.', NULL, 'HOLDING', NULL, NULL, NULL, NULL, NULL, 1797235837466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-031', 'Ví da nâu', 'WALLET', 'Căng tin', 1797140437466, 'Tủ B · Ngăn 02', 'Ví da màu nâu, khóa kéo, có thẻ ngân hàng xanh bên trong.', NULL, 'HOLDING', NULL, NULL, NULL, NULL, NULL, 1797140437466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-029', 'Điện thoại', 'PHONE', 'Phòng học', 1796955337466, 'Tủ C · Ngăn 01', 'Ốp lưng trong suốt, hình mèo cam, màn hình nứt góc.', NULL, 'VERIFYING', NULL, NULL, NULL, NULL, NULL, 1796955337466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-026', 'Chùm chìa khóa', 'KEY', 'Sảnh A', 1796779837466, 'Tủ A · Ngăn 02', '03 chìa kim loại, móc khóa màu xanh. Có dây đeo ngắn. Một chìa có chấm sơn đỏ.', NULL, 'HOLDING', NULL, NULL, NULL, NULL, NULL, 1796779837466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-024', 'Chìa khóa xe', 'KEY', 'Sảnh A', 1796271637466, 'Tủ A · Ngăn 05', 'Chìa xe máy, móc khóa hình gấu nâu.', NULL, 'HOLDING', NULL, NULL, NULL, NULL, NULL, 1796271637466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-023', 'Ô gấp', 'OTHER', 'Nhà xe', 1795687237466, 'Tủ C · Ngăn 03', 'Ô gấp màu đen, tay cầm có dây buộc đỏ.', NULL, 'HOLDING', NULL, NULL, NULL, NULL, NULL, 1795687237466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-022', 'Áo khoác', 'OTHER', 'Sân thể thao', 1794131137466, 'Tủ C · Ngăn 06', 'Áo khoác gió màu đen, size M, logo CLB bóng rổ.', NULL, 'HOLDING', NULL, NULL, NULL, NULL, NULL, 1794131137466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-021', 'Sách lập trình', 'BOOK', 'Thư viện', 1795489537466, 'Tủ B · Ngăn 04', 'Giáo trình Java, bìa xanh, ghi tên ở trang đầu.', NULL, 'RETURNED', 'Lê Quốc Bảo', 'SV-1042', 1796454337466, NULL, 86, 1795489537466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-019', 'Thẻ sinh viên', 'CARD', 'Phòng học', 1794876637466, 'Tủ B · Ngăn 03', 'Thẻ sinh viên khoa CNTT, góc thẻ bị cong.', NULL, 'RETURNED', 'Phạm Thu Hà', 'SV-0877', 1795763137466, NULL, 86, 1794876637466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-018', 'Tai nghe', 'PHONE', 'Căng tin', 1794378337466, 'Tủ A · Ngăn 07', 'Tai nghe không dây trắng, hộp sạc có sticker ngôi sao.', NULL, 'RETURNED', 'Đỗ Gia Huy', 'SV-1311', 1795158337466, NULL, 86, 1794378337466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-016', 'Bình nước', 'OTHER', 'Sân thể thao', 1793704237466, 'Tủ A · Ngăn 08', 'Bình giữ nhiệt màu xanh mint, có vết móp ở đáy.', NULL, 'RETURNED', 'Vũ Mai Anh', 'SV-0590', 1794553537466, NULL, 86, 1793704237466);
INSERT INTO `items` (`id`, `name`, `category`, `found_place`, `found_at`, `storage`, `features`, `photo_uri`, `status`, `receiver_name`, `receiver_id`, `returned_at`, `signature_path`, `match_score`, `created_at`) VALUES ('FB-014', 'Ví nhỏ', 'WALLET', 'Sảnh A', 1793066137466, 'Tủ B · Ngăn 06', 'Ví vải hoa nhí, khóa kéo hỏng.', NULL, 'RETURNED', 'Ngô Thùy Linh', 'SV-0734', 1793775937466, NULL, 86, 1793066137466);

-- item_logs
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (1, 'FB-032', 1797237037466, 'Tiếp nhận tại Thư viện, lưu ở Tủ B · Ngăn 01', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (2, 'FB-031', 1797141637466, 'Tiếp nhận tại Căng tin, lưu ở Tủ B · Ngăn 02', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (3, 'FB-029', 1796956537466, 'Tiếp nhận tại Phòng học, lưu ở Tủ C · Ngăn 01', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (4, 'FB-029', 1797252157466, 'Mở yêu cầu nhận đồ, chờ xác minh', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (5, 'FB-026', 1796781037466, 'Tiếp nhận tại Sảnh A, lưu ở Tủ A · Ngăn 02', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (6, 'FB-024', 1796272837466, 'Tiếp nhận tại Sảnh A, lưu ở Tủ A · Ngăn 05', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (7, 'FB-023', 1795688437466, 'Tiếp nhận tại Nhà xe, lưu ở Tủ C · Ngăn 03', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (8, 'FB-022', 1794132337466, 'Tiếp nhận tại Sân thể thao, lưu ở Tủ C · Ngăn 06', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (9, 'FB-021', 1795490737466, 'Tiếp nhận tại Thư viện, lưu ở Tủ B · Ngăn 04', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (10, 'FB-021', 1796453737466, 'Xác minh thành công: Lê Quốc Bảo', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (11, 'FB-021', 1796454337466, 'Bàn giao cho Lê Quốc Bảo (SV-1042)', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (12, 'FB-019', 1794877837466, 'Tiếp nhận tại Phòng học, lưu ở Tủ B · Ngăn 03', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (13, 'FB-019', 1795762537466, 'Xác minh thành công: Phạm Thu Hà', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (14, 'FB-019', 1795763137466, 'Bàn giao cho Phạm Thu Hà (SV-0877)', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (15, 'FB-018', 1794379537466, 'Tiếp nhận tại Căng tin, lưu ở Tủ A · Ngăn 07', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (16, 'FB-018', 1795157737466, 'Xác minh thành công: Đỗ Gia Huy', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (17, 'FB-018', 1795158337466, 'Bàn giao cho Đỗ Gia Huy (SV-1311)', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (18, 'FB-016', 1793705437466, 'Tiếp nhận tại Sân thể thao, lưu ở Tủ A · Ngăn 08', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (19, 'FB-016', 1794552937466, 'Xác minh thành công: Vũ Mai Anh', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (20, 'FB-016', 1794553537466, 'Bàn giao cho Vũ Mai Anh (SV-0590)', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (21, 'FB-014', 1793067337466, 'Tiếp nhận tại Sảnh A, lưu ở Tủ B · Ngăn 06', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (22, 'FB-014', 1793775337466, 'Xác minh thành công: Ngô Thùy Linh', '');
INSERT INTO `item_logs` (`id`, `item_id`, `time`, `text`, `actor`) VALUES (23, 'FB-014', 1793775937466, 'Bàn giao cho Ngô Thùy Linh (SV-0734)', '');

-- claims

-- lost_reports
INSERT INTO `lost_reports` (`id`, `name`, `student_id`, `phone`, `item_name`, `category`, `description`, `place`, `lost_at`, `created_at`, `resolved_item_id`, `by_student`) VALUES ('BM-005', 'Nguyễn Minh An', 'SV-DEMO-01', '0901 234 567', 'Chùm chìa khóa', 'KEY', 'Có 03 chìa, một chìa có chấm sơn đỏ. Móc khóa xanh có chữ A ở mặt sau.', 'Sảnh A', 1796820157466, 1796830957466, NULL, 0);
INSERT INTO `lost_reports` (`id`, `name`, `student_id`, `phone`, `item_name`, `category`, `description`, `place`, `lost_at`, `created_at`, `resolved_item_id`, `by_student`) VALUES ('BM-004', 'Trần Thu Hằng', 'SV-2210', '0938 111 222', 'Thẻ sinh viên', 'CARD', 'Thẻ sinh viên khoa Kinh tế, có ảnh, tên Trần Thu Hằng.', 'Thư viện', 1797172957466, 1797254557466, NULL, 0);
INSERT INTO `lost_reports` (`id`, `name`, `student_id`, `phone`, `item_name`, `category`, `description`, `place`, `lost_at`, `created_at`, `resolved_item_id`, `by_student`) VALUES ('BM-003', 'Lê Văn Tùng', 'SV-1588', '0977 456 789', 'Tai nghe không dây', 'PHONE', 'Hộp sạc màu đen, có khắc chữ T.', 'Phòng học', 1797082957466, 1797086557466, NULL, 0);

-- audit_log
COMMIT;
