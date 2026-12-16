CREATE DATABASE IF NOT EXISTS sms_dashboard CHARACTER SET utf8mb4;
USE sms_dashboard;

CREATE TABLE IF NOT EXISTS sms_report (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  date_time DATETIME NOT NULL,
  msg_type VARCHAR(50),
  title VARCHAR(200),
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
  message TEXT,
  header_name VARCHAR(32),
  template_id VARCHAR(64),
  claimed_at DATETIME NULL,
  replied TINYINT(1) NOT NULL DEFAULT 0,
  reply_text TEXT,
  replied_at DATETIME NULL,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_sms_report_date_time (date_time),
  KEY idx_sms_report_conv_name (conv_name),
  KEY idx_sms_report_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sms_bulk (
  sl_no BIGINT AUTO_INCREMENT PRIMARY KEY,
  report_id BIGINT NOT NULL,
  phone VARCHAR(25) NOT NULL,
  result VARCHAR(20) NOT NULL DEFAULT 'pending',
  last_error VARCHAR(255),
  sent_at DATETIME NULL,
  CONSTRAINT fk_bulk_report FOREIGN KEY (report_id) REFERENCES sms_report(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ws_login (
  username VARCHAR(50) PRIMARY KEY,
  pwd VARCHAR(255) NOT NULL,
  application VARCHAR(80) NOT NULL DEFAULT 'user',
  status VARCHAR(10) NOT NULL DEFAULT 'Y',
  header_name VARCHAR(32),
  template_id VARCHAR(64)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS dlt_template (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  header_name VARCHAR(32) NOT NULL,
  template_id VARCHAR(64) NOT NULL,
  body TEXT,
  active TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Default login: admin / Admin@123 (change it after first sign-in)
INSERT IGNORE INTO ws_login VALUES ('admin',
 'pbkdf2$120000$H3XahPU3rhAqYQh96k4j9Q==$RgZEqXBTePGShDKmpk8V434Ko+QizQ8HE4AgDwnvCjE=',
 'admin','Y','NICSMS','1107000000000000001');

-- Sample template IDs are placeholders, not real DLT registrations
INSERT IGNORE INTO dlt_template (id,name,header_name,template_id,body,active) VALUES
 (1,'Meeting notice','NICSMS','1107000000000000001','Meeting on {#var#} at {#var#}, venue {#var#}. Kindly attend.',1),
 (2,'Reminder','NICSMS','1107000000000000002','Reminder: {#var#} is scheduled today. Please be on time.',1),
 (3,'Cancellation','NICSMS','1107000000000000003','The meeting on {#var#} stands cancelled.',1);

INSERT IGNORE INTO sms_report
 (id,date_time,msg_type,title,date_meet,time_meet,venue_meet,phone,emp_code,status,retry_count,last_error,
  convenor,title_label,conv_name,message,header_name,template_id,replied,reply_text,replied_at) VALUES
 (1,NOW()-INTERVAL 5 DAY,'Meeting','Budget review','2026-12-10','11:00','Hall A','9000000001','E001','sent',0,NULL,'R. Kumar','Convenor','Hyderabad Centre','Meeting on 10 Dec at 11:00, venue Hall A. Kindly attend.','NICSMS','1107000000000000001',0,NULL,NULL),
 (2,NOW()-INTERVAL 4 DAY,'Meeting','Project sync','2026-12-11','15:00','Room 2','9000000002','E002','replied',0,NULL,'S. Devi','Convenor','Delhi Centre','Meeting on 11 Dec at 15:00, venue Room 2. Kindly attend.','NICSMS','1107000000000000001',1,'Will attend',NOW()-INTERVAL 3 DAY),
 (3,NOW()-INTERVAL 3 DAY,'Reminder','Training','2026-12-12','10:00','Lab 1','9000001111','E003','linkfail1',0,'Simulated link failure','R. Kumar','Convenor','Hyderabad Centre','Reminder: Training is scheduled today. Please be on time.','NICSMS','1107000000000000002',0,NULL,NULL),
 (4,NOW()-INTERVAL 2 DAY,'Reminder','Audit','2026-12-13','09:30','Hall B','9000000000','E004','linkfail2',1,'Simulated link failure','S. Devi','Convenor','Delhi Centre','Reminder: Audit is scheduled today. Please be on time.','NICSMS','1107000000000000002',0,NULL,NULL),
 (5,NOW()-INTERVAL 1 DAY,'Notice','Cancellation','2026-12-14','12:00','Hall A','9000000005','E005','not sent',0,NULL,'R. Kumar','Convenor','Hyderabad Centre','The meeting on 14 Dec stands cancelled.','NICSMS','1107000000000000003',0,NULL,NULL),
 (6,NOW()-INTERVAL 2 HOUR,'Meeting','Weekly review','2026-12-15','16:00','Room 4','9000000006','E006','inqueue',0,NULL,'S. Devi','Convenor','Delhi Centre','Meeting on 15 Dec at 16:00, venue Room 4. Kindly attend.','NICSMS','1107000000000000001',0,NULL,NULL);
