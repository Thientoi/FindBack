-- FindBack 3.0 - cấu trúc CSDL SQLite (file findback.db trên điện thoại)
-- Sinh tự động bởi SqlExportTest từ các @Entity Room trong data/FindBackDb.kt
PRAGMA foreign_keys = ON;

CREATE TABLE `users` (`username` TEXT NOT NULL, `full_name` TEXT NOT NULL, `role` TEXT NOT NULL, `student_id` TEXT, `password_hash` TEXT NOT NULL, `active` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, PRIMARY KEY(`username`));

CREATE TABLE `items` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `found_place` TEXT NOT NULL, `found_at` INTEGER NOT NULL, `storage` TEXT NOT NULL, `features` TEXT NOT NULL, `photo_uri` TEXT, `status` TEXT NOT NULL, `receiver_name` TEXT, `receiver_id` TEXT, `returned_at` INTEGER, `signature_path` TEXT, `match_score` INTEGER, `created_at` INTEGER NOT NULL, PRIMARY KEY(`id`));
CREATE INDEX `index_items_status` ON `items` (`status`);
CREATE INDEX `index_items_storage` ON `items` (`storage`);

CREATE TABLE `item_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `item_id` TEXT NOT NULL, `time` INTEGER NOT NULL, `text` TEXT NOT NULL, `actor` TEXT NOT NULL, FOREIGN KEY(`item_id`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX `index_item_logs_item_id` ON `item_logs` (`item_id`);

CREATE TABLE `claims` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `item_id` TEXT NOT NULL, `name` TEXT NOT NULL, `student_id` TEXT NOT NULL, `time` INTEGER NOT NULL, `accepted` INTEGER NOT NULL, `reason` TEXT NOT NULL, `score` INTEGER NOT NULL, `staff` TEXT NOT NULL, FOREIGN KEY(`item_id`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX `index_claims_item_id` ON `claims` (`item_id`);
CREATE INDEX `index_claims_student_id` ON `claims` (`student_id`);

CREATE TABLE `lost_reports` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `student_id` TEXT NOT NULL, `phone` TEXT NOT NULL, `item_name` TEXT NOT NULL, `category` TEXT NOT NULL, `description` TEXT NOT NULL, `place` TEXT NOT NULL, `lost_at` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `resolved_item_id` TEXT, `by_student` INTEGER NOT NULL, PRIMARY KEY(`id`));
CREATE INDEX `index_lost_reports_student_id` ON `lost_reports` (`student_id`);
CREATE INDEX `index_lost_reports_resolved_item_id` ON `lost_reports` (`resolved_item_id`);

CREATE TABLE `audit_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `time` INTEGER NOT NULL, `username` TEXT NOT NULL, `action` TEXT NOT NULL, `detail` TEXT NOT NULL);
CREATE INDEX `index_audit_log_time` ON `audit_log` (`time`);
CREATE INDEX `index_audit_log_username` ON `audit_log` (`username`);

