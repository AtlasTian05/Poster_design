-- 高校海报设计竞赛管理系统 / MySQL 8 / UTF-8
-- 空库初始化；不删除已有记录。数据库由部署者创建并选择。
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS users (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 username VARCHAR(24) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL,
 display_name VARCHAR(30) NOT NULL,
 role VARCHAR(16) NOT NULL CHECK(role IN ('PARTICIPANT','JUDGE','ADMIN')),
 enabled TINYINT NOT NULL DEFAULT 1,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS stored_files (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 owner_id BIGINT NOT NULL,
 storage_key VARCHAR(100) NOT NULL UNIQUE,
 purpose VARCHAR(8) NOT NULL CHECK(purpose IN ('WORK','COVER')),
 byte_size BIGINT NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(owner_id) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS competitions (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 title VARCHAR(80) NOT NULL,
 category VARCHAR(20) NOT NULL,
 description TEXT NOT NULL,
 deadline DATETIME NOT NULL,
 cover_id BIGINT NOT NULL,
 featured TINYINT NOT NULL DEFAULT 0,
 status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','OPEN','JUDGING','PUBLISHED')),
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(cover_id) REFERENCES stored_files(id),
 INDEX idx_competitions_status_deadline(status,deadline)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS teams (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 competition_id BIGINT NOT NULL,
 captain_id BIGINT NOT NULL,
 name VARCHAR(40) NOT NULL,
 invite_code VARCHAR(32) NOT NULL UNIQUE,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY uq_team_competition(id,competition_id),
 FOREIGN KEY(competition_id) REFERENCES competitions(id),
 FOREIGN KEY(captain_id) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS team_members (
 team_id BIGINT NOT NULL,
 competition_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(team_id,user_id),
 UNIQUE KEY uq_member_competition(competition_id,user_id),
 FOREIGN KEY(team_id,competition_id) REFERENCES teams(id,competition_id),
 FOREIGN KEY(user_id) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS entries (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 competition_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 team_id BIGINT UNIQUE,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(team_id,competition_id) REFERENCES teams(id,competition_id),
 UNIQUE KEY uq_entry(competition_id,user_id),
 FOREIGN KEY(competition_id) REFERENCES competitions(id),
 FOREIGN KEY(user_id) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS works (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 entry_id BIGINT NOT NULL UNIQUE,
 title VARCHAR(80) NOT NULL,
 description TEXT NOT NULL,
 audit_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK(audit_status IN ('PENDING','APPROVED','REJECTED')),
 audit_comment VARCHAR(500) NOT NULL DEFAULT '',
 audited_by BIGINT NULL,
 audited_at DATETIME NULL,
 award_label VARCHAR(40) NOT NULL DEFAULT '',
 FOREIGN KEY(audited_by) REFERENCES users(id),
 file_id BIGINT NOT NULL,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(entry_id) REFERENCES entries(id),
 FOREIGN KEY(file_id) REFERENCES stored_files(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS judge_assignments (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 work_id BIGINT NOT NULL,
 judge_id BIGINT NOT NULL,
 UNIQUE KEY uq_assignment(work_id,judge_id),
 FOREIGN KEY(work_id) REFERENCES works(id),
 FOREIGN KEY(judge_id) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS reviews (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 assignment_id BIGINT NOT NULL UNIQUE,
 score DECIMAL(5,2) NOT NULL CHECK(score BETWEEN 0 AND 100),
 comment VARCHAR(1000) NOT NULL,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(assignment_id) REFERENCES judge_assignments(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS competition_results (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 competition_id BIGINT NOT NULL,
 work_id BIGINT NOT NULL UNIQUE,
 average_score DECIMAL(5,2) NOT NULL,
 rank_no INT NOT NULL,
 award_label VARCHAR(40) NOT NULL DEFAULT '',
 published_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(competition_id) REFERENCES competitions(id),
 FOREIGN KEY(work_id) REFERENCES works(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS announcements (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 competition_id BIGINT NOT NULL,
 title VARCHAR(80) NOT NULL,
 content TEXT NOT NULL,
 published TINYINT NOT NULL DEFAULT 0,
 author_id BIGINT NOT NULL,
 cover_id BIGINT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(competition_id) REFERENCES competitions(id),
 FOREIGN KEY(author_id) REFERENCES users(id),
 CONSTRAINT fk_announcements_cover FOREIGN KEY(cover_id) REFERENCES stored_files(id) ON DELETE SET NULL,
 INDEX idx_announcements_competition(competition_id,published,updated_at)
) ENGINE=InnoDB;

-- 收藏与消息已读状态；不改变赛事、参赛和评分的业务数据。
CREATE TABLE IF NOT EXISTS competition_favorites (
 user_id BIGINT NOT NULL,
 competition_id BIGINT NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(user_id,competition_id),
 FOREIGN KEY(user_id) REFERENCES users(id),
 FOREIGN KEY(competition_id) REFERENCES competitions(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS notification_reads (
 user_id BIGINT NOT NULL,
 notification_key VARCHAR(120) NOT NULL,
 read_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(user_id,notification_key),
 FOREIGN KEY(user_id) REFERENCES users(id)
) ENGINE=InnoDB;

-- v5 作品互动、资料、邀请、新闻及证书
CREATE TABLE IF NOT EXISTS user_profiles (
 user_id BIGINT PRIMARY KEY,
 school VARCHAR(100) NOT NULL DEFAULT '',
 email VARCHAR(254) NOT NULL DEFAULT '',
 phone VARCHAR(24) NOT NULL DEFAULT '',
 gender VARCHAR(16) NOT NULL DEFAULT '',
 avatar_id BIGINT NULL,
 credential_version INT NOT NULL DEFAULT 0,
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE,
 FOREIGN KEY(avatar_id) REFERENCES stored_files(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS work_likes (
 work_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(work_id,user_id),
 FOREIGN KEY(work_id) REFERENCES works(id) ON DELETE CASCADE,
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS team_details (
 team_id BIGINT PRIMARY KEY,
 advisor VARCHAR(800) NOT NULL DEFAULT '',
 FOREIGN KEY(team_id) REFERENCES teams(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS team_invitations (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 team_id BIGINT NOT NULL,
 sender_id BIGINT NOT NULL,
 recipient_id BIGINT NOT NULL,
 status VARCHAR(12) NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','ACCEPTED','DECLINED','WITHDRAWN')),
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uq_team_invitation_recipient(team_id,recipient_id),
 INDEX idx_team_invitation_recipient(recipient_id,updated_at),
 INDEX idx_team_invitation_sender(sender_id,updated_at),
 FOREIGN KEY(team_id) REFERENCES teams(id) ON DELETE CASCADE,
 FOREIGN KEY(sender_id) REFERENCES users(id),
 FOREIGN KEY(recipient_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS platform_news (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 title VARCHAR(80) NOT NULL,
 content TEXT NOT NULL,
 author_id BIGINT NOT NULL,
 cover_id BIGINT NULL,
 published TINYINT NOT NULL DEFAULT 0,
 published_at DATETIME NULL,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_platform_news_publication(published,published_at,id),
 FOREIGN KEY(author_id) REFERENCES users(id),
 CONSTRAINT fk_platform_news_cover FOREIGN KEY(cover_id) REFERENCES stored_files(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS award_certificates (
 result_id BIGINT PRIMARY KEY,
 recipient_names VARCHAR(180) NOT NULL,
 FOREIGN KEY(result_id) REFERENCES competition_results(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS verified_phones (
 user_id BIGINT PRIMARY KEY,
 phone VARCHAR(11) NOT NULL UNIQUE,
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sms_challenges (
 phone VARCHAR(11) PRIMARY KEY,
 purpose VARCHAR(8) NOT NULL,
 user_id BIGINT NULL,
 code_hash VARCHAR(100) NOT NULL DEFAULT '',
 attempts TINYINT NOT NULL DEFAULT 0,
 used TINYINT NOT NULL DEFAULT 0,
 issued_at DATETIME NOT NULL,
 expires_at DATETIME NOT NULL,
 INDEX idx_sms_challenges_issued(issued_at)
) ENGINE=InnoDB;
