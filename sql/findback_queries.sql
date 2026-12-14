-- FindBack 3.0 - các câu truy vấn app đang dùng (lấy từ FindBackDao trong data/FindBackDb.kt)
-- Chạy được trên DB Browser for SQLite sau khi nạp findback_schema.sql và findback_data.sql,
-- hoặc trong Android Studio > App Inspection > Database Inspector khi app đang chạy.

-- 1. Danh sách hồ sơ, mới nhất trước (màn Hồ sơ)
SELECT id, name, category, found_place, storage, status
FROM items
ORDER BY found_at DESC;

-- 2. Nhật ký xử lý của một hồ sơ (quan hệ 1-n items -> item_logs)
SELECT l.time, l.actor, l.text
FROM item_logs l
WHERE l.item_id = 'FB-026'
ORDER BY l.time, l.id;

-- 3. Số hồ sơ theo trạng thái (thẻ thống kê trong màn Quản trị > CSDL)
SELECT status, COUNT(*) AS total
FROM items
GROUP BY status;

-- 4. Số thao tác theo người dùng (màn Quản trị > CSDL)
SELECT username, COUNT(*) AS total
FROM audit_log
GROUP BY username
ORDER BY total DESC;

-- 5. Báo mất còn mở (chưa gắn với hồ sơ nào)
SELECT id, name, student_id, item_name, place
FROM lost_reports
WHERE resolved_item_id IS NULL
ORDER BY created_at DESC;

-- 6. Báo mất đã được trả, kèm hồ sơ tương ứng
SELECT r.id AS bao_mat, r.name, i.id AS ho_so, i.name AS mon_do, i.receiver_name
FROM lost_reports r
JOIN items i ON i.id = r.resolved_item_id;

-- 7. Lịch sử yêu cầu nhận đồ bị từ chối theo MSSV (dùng cho cảnh báo gian lận)
SELECT student_id, COUNT(*) AS so_lan_bi_tu_choi
FROM claims
WHERE accepted = 0
GROUP BY student_id;

-- 8. Tài khoản đang bị khóa
SELECT username, full_name, role
FROM users
WHERE active = 0;

-- 9. Kiểm tra xóa dây chuyền: xóa một hồ sơ thì nhật ký của nó cũng mất
-- PRAGMA foreign_keys = ON;
-- DELETE FROM items WHERE id = 'FB-026';
-- SELECT COUNT(*) FROM item_logs WHERE item_id = 'FB-026';  -- kết quả 0
