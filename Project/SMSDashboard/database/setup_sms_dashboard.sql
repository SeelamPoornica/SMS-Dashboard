-- =====================================================================
-- SMS Dashboard & Dispatch Management System  -  setup_sms_dashboard.sql
-- Safe to re-run: tables use IF NOT EXISTS, sample rows use INSERT IGNORE.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS sms_dashboard
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE sms_dashboard;

CREATE TABLE IF NOT EXISTS ws_login (
    username VARCHAR(50) PRIMARY KEY,
    pwd VARCHAR(255) NOT NULL,
    phone VARCHAR(25),
    conv_name VARCHAR(120),
    application VARCHAR(80) NOT NULL DEFAULT 'user',
    status VARCHAR(10) NOT NULL DEFAULT 'Y',
    header_name VARCHAR(32),
    template_id VARCHAR(64)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dlt_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    header_name VARCHAR(32) NOT NULL,
    template_id VARCHAR(64) NOT NULL,
    body TEXT,
    active TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sms_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    date_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    msg_type VARCHAR(50),
    title VARCHAR(200),
    message_body TEXT,
    header_name VARCHAR(32),
    template_id VARCHAR(64),
    date_meet VARCHAR(40),
    time_meet VARCHAR(40),
    venue_meet VARCHAR(150),
    phone VARCHAR(25) NOT NULL,
    emp_code VARCHAR(50),
    status VARCHAR(30) NOT NULL DEFAULT 'not sent',
    retry_count INT NOT NULL DEFAULT 0,
    last_error TEXT,
    convenor VARCHAR(120),
    title_label VARCHAR(150),
    conv_name VARCHAR(120),
    replied TINYINT(1) NOT NULL DEFAULT 0,
    reply_text TEXT,
    replied_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sms_report_date_time (date_time),
    INDEX idx_sms_report_status (status),
    INDEX idx_sms_report_conv_name (conv_name),
    INDEX idx_sms_report_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sms_bulk (
    sl_no BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    phone VARCHAR(25) NOT NULL,
    result VARCHAR(20) NOT NULL DEFAULT 'pending',
    last_error VARCHAR(255),
    sent_at DATETIME NULL,
    INDEX idx_sms_bulk_report_id (report_id),
    CONSTRAINT fk_sms_bulk_report
        FOREIGN KEY (report_id) REFERENCES sms_report(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- Sample users. Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes (120,000 iterations).
-- Login with:  admin / admin123 , operator / operator123 , hyd_ops / hyd12345 , olduser / old12345 (disabled)
-- ---------------------------------------------------------------------
INSERT IGNORE INTO ws_login (username, pwd, phone, conv_name, application, status, header_name, template_id) VALUES
('admin',    'pbkdf2_sha256$120000$PKHmqDxyNJjbcbQAnJ6E6Q==$ldN8rZXXNqD+/4FhigUxttROnUkPCExaM+1PsusADVE=',    '9876500001', 'Head Office',      'admin',    'Y', 'SHARSMS', '1107170000000000001'),
('operator', 'pbkdf2_sha256$120000$raBj5sIoVUB0ByPhDc0yWQ==$9t9qt9a5K1c2OYje2tROx0CTVCn0tfB2IxzHYnXwbww=', '9876500002', 'Chennai Center',  'operator', 'Y', 'SHARSMS', '1107170000000000002'),
('hyd_ops',  'pbkdf2_sha256$120000$QgnemoZMpaROjdTupOLWlA==$gx/TM1VfCclOfK88djes2PKcGOOyJZU8YrTjZ6s1Ayk=',    '9876500003', 'Hyderabad Center', 'operator', 'Y', 'SHARSMS', '1107170000000000003'),
('olduser',  'pbkdf2_sha256$120000$+IuCIcEAfPMLN4oGM68phA==$W11rvHBoionO2NwU1Wc/9LslwVyXTk3qeunEPbzRnJE=',    '9876500004', 'Pune Center',      'operator', 'N', NULL, NULL);

-- ---------------------------------------------------------------------
-- DLT templates (3 active, 1 inactive)
-- ---------------------------------------------------------------------
INSERT IGNORE INTO dlt_template (id, name, header_name, template_id, body, active) VALUES
(1, 'Shift Advisory',  'SHARSMS', '1107170000000000001', 'Dear Team, your shift for tomorrow starts at 08:00 AM. Please report on time. - SHARSMS', 1),
(2, 'Meeting Alert',   'SHARSMS', '1107170000000000002', 'Reminder: Team meeting scheduled as per the notice. Attendance is mandatory. - SHARSMS', 1),
(3, 'System Advisory', 'SHARSMS', '1107170000000000003', 'Advisory: System maintenance tonight 11 PM to 1 AM. Services may be unavailable. - SHARSMS', 1),
(4, 'Legacy Greeting', 'SHARSMS', '1107170000000000004', 'Season greetings from all of us. - SHARSMS', 0);

-- ---------------------------------------------------------------------
-- sms_report: around 2026-12-15, every status represented
--   ids 11 and 12 fall OUTSIDE 2026-12-15 (day before / day after) to prove range filtering
--   phone ending 999 always fails in simulation mode (useful for retry tests)
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sms_report
(id, date_time, msg_type, title, message_body, header_name, template_id, date_meet, time_meet, venue_meet, phone, emp_code, status, retry_count, last_error, convenor, title_label, conv_name, replied, reply_text, replied_at) VALUES
(1,  '2026-12-15 08:05:00', 'single', 'Shift Advisory', 'Dear Team, your shift for tomorrow starts at 08:00 AM. Please report on time. - SHARSMS', 'SHARSMS', '1107170000000000001', NULL, NULL, NULL, '9876511001', 'admin',    'sent',      0, NULL, 'R. Kumar', 'Shift',   'Chennai Center',   0, NULL, NULL),
(2,  '2026-12-15 08:40:00', 'single', 'Meeting Alert',  'Reminder: Team meeting scheduled as per the notice. Attendance is mandatory. - SHARSMS', 'SHARSMS', '1107170000000000002', '2026-12-15', '11:00', 'Conference Room A', '9876511002', 'operator', 'sent', 0, NULL, 'S. Devi', 'Meeting', 'Chennai Center',   0, NULL, NULL),
(3,  '2026-12-15 09:15:00', 'bulk',   'Night Crew Shift Advisory', 'Dear Team, your shift for tomorrow starts at 08:00 AM. Please report on time. - SHARSMS', 'SHARSMS', '1107170000000000001', NULL, NULL, NULL, 'BULK (3 recipients)', 'admin', 'sent', 0, NULL, 'R. Kumar', 'Shift', 'Head Office', 0, NULL, NULL),
(4,  '2026-12-15 10:02:00', 'bulk',   'System Advisory', 'Advisory: System maintenance tonight 11 PM to 1 AM. Services may be unavailable. - SHARSMS', 'SHARSMS', '1107170000000000003', NULL, NULL, NULL, 'BULK (5 recipients)', 'operator', 'linkfail1', 0, '2 recipient(s) still pending: Gateway timeout', 'S. Devi', 'Advisory', 'Chennai Center', 0, NULL, NULL),
(5,  '2026-12-15 10:30:00', 'single', 'Meeting Alert',  'Reminder: Team meeting scheduled as per the notice. Attendance is mandatory. - SHARSMS', 'SHARSMS', '1107170000000000002', '2026-12-16', '10:30', 'Board Room', '9876511003', 'operator', 'linkfail1', 0, 'Gateway link failure', 'A. Rao', 'Meeting', 'Hyderabad Center', 0, NULL, NULL),
(6,  '2026-12-15 11:10:00', 'single', 'System Advisory', 'Advisory: System maintenance tonight 11 PM to 1 AM. Services may be unavailable. - SHARSMS', 'SHARSMS', '1107170000000000003', NULL, NULL, NULL, '9876511999', 'hyd_ops', 'linkfail2', 1, 'Simulated gateway link failure (retry 1)', 'A. Rao', 'Advisory', 'Hyderabad Center', 0, NULL, NULL),
(7,  '2026-12-15 11:45:00', 'single', 'Shift Advisory', 'Dear Team, your shift for tomorrow starts at 08:00 AM. Please report on time. - SHARSMS', 'SHARSMS', '1107170000000000001', NULL, NULL, NULL, '9876511004', 'operator', 'not sent', 0, NULL, 'S. Devi', 'Shift', 'Chennai Center', 0, NULL, NULL),
(8,  '2026-12-15 12:20:00', 'single', 'Meeting Alert',  'Reminder: Team meeting scheduled as per the notice. Attendance is mandatory. - SHARSMS', 'SHARSMS', '1107170000000000002', '2026-12-17', '09:30', 'Annex Hall', '9876511005', 'admin', 'inqueue', 0, NULL, 'R. Kumar', 'Meeting', 'Head Office', 0, NULL, NULL),
(9,  '2026-12-15 13:05:00', 'single', 'Shift Advisory', 'Dear Team, your shift for tomorrow starts at 08:00 AM. Please report on time. - SHARSMS', 'SHARSMS', '1107170000000000001', NULL, NULL, NULL, '9876511006', 'operator', 'replied', 0, NULL, 'S. Devi', 'Shift', 'Chennai Center', 1, 'Received. Will report on time.', '2026-12-15 13:22:00'),
(10, '2026-12-15 14:00:00', 'bulk',   'All Hands Meeting Alert', 'Reminder: Team meeting scheduled as per the notice. Attendance is mandatory. - SHARSMS', 'SHARSMS', '1107170000000000002', '2026-12-18', '15:00', 'Main Auditorium', 'BULK (4 recipients)', 'admin', 'not sent', 0, NULL, 'R. Kumar', 'Meeting', 'Head Office', 0, NULL, NULL),
(11, '2026-12-14 17:30:00', 'single', 'Shift Advisory', 'Dear Team, your shift for tomorrow starts at 08:00 AM. Please report on time. - SHARSMS', 'SHARSMS', '1107170000000000001', NULL, NULL, NULL, '9876511007', 'operator', 'sent', 0, NULL, 'S. Devi', 'Shift', 'Chennai Center', 0, NULL, NULL),
(12, '2026-12-16 09:00:00', 'single', 'System Advisory', 'Advisory: System maintenance tonight 11 PM to 1 AM. Services may be unavailable. - SHARSMS', 'SHARSMS', '1107170000000000003', NULL, NULL, NULL, '9876511008', 'hyd_ops', 'sent', 0, NULL, 'A. Rao', 'Advisory', 'Hyderabad Center', 0, NULL, NULL),
(13, '2026-12-15 15:45:00', 'single', 'Meeting Alert',  'Reminder: Team meeting scheduled as per the notice. Attendance is mandatory. - SHARSMS', 'SHARSMS', '1107170000000000002', '2026-12-16', '14:00', 'Training Room', '9876511009', 'hyd_ops', 'sent', 0, NULL, 'A. Rao', 'Meeting', 'Hyderabad Center', 0, NULL, NULL),
(14, '2026-12-15 16:30:00', 'bulk',   'Shift Advisory', 'Dear Team, your shift for tomorrow starts at 08:00 AM. Please report on time. - SHARSMS', 'SHARSMS', '1107170000000000001', NULL, NULL, NULL, 'BULK (2 recipients)', 'hyd_ops', 'sent', 0, NULL, 'A. Rao', 'Shift', 'Hyderabad Center', 0, NULL, NULL);

-- ---------------------------------------------------------------------
-- sms_bulk: per-recipient ledger (pending + sent + invalid)
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sms_bulk (sl_no, report_id, phone, result, last_error, sent_at) VALUES
(1,  3,  '9876522001', 'sent',    NULL, '2026-12-15 09:15:02'),
(2,  3,  '9876522002', 'sent',    NULL, '2026-12-15 09:15:03'),
(3,  3,  '9876522003', 'sent',    NULL, '2026-12-15 09:15:04'),
(4,  4,  '9876523001', 'sent',    NULL, '2026-12-15 10:02:02'),
(5,  4,  '9876523002', 'sent',    NULL, '2026-12-15 10:02:03'),
(6,  4,  '9876523003', 'pending', 'Gateway timeout', NULL),
(7,  4,  '9876523004', 'pending', 'Gateway timeout', NULL),
(8,  4,  '98765230',   'invalid', 'Invalid mobile number', NULL),
(9,  10, '9876524001', 'pending', NULL, NULL),
(10, 10, '9876524002', 'pending', NULL, NULL),
(11, 10, '9876524003', 'pending', NULL, NULL),
(12, 10, '9876524004', 'pending', NULL, NULL),
(13, 14, '9876525001', 'sent',    NULL, '2026-12-15 16:30:02'),
(14, 14, '9876525002', 'sent',    NULL, '2026-12-15 16:30:03');
