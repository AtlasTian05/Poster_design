-- Current coursework schema + fictional fixtures. Import only into an empty database.
-- DEMO ONLY password: JianxingDemo!2026; do not deploy unchanged.
-- Copy seed-files/* into APP_STORAGE and set APP_SEED=false.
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
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(competition_id) REFERENCES competitions(id),
 FOREIGN KEY(author_id) REFERENCES users(id),
 INDEX idx_announcements_competition(competition_id,published,updated_at)
) ENGINE=InnoDB;

START TRANSACTION;
INSERT INTO users(id,username,password_hash,display_name,role) VALUES
(1,'admin','$2b$12$1OB36FVHfeEcpYtUUoywKuW7wauUKab8VO0Ef1N7S229K1OOvi.oq','赛事管理','ADMIN'),
(2,'student','$2b$12$1OB36FVHfeEcpYtUUoywKuW7wauUKab8VO0Ef1N7S229K1OOvi.oq','山禾','PARTICIPANT'),
(3,'student2','$2b$12$1OB36FVHfeEcpYtUUoywKuW7wauUKab8VO0Ef1N7S229K1OOvi.oq','青石','PARTICIPANT'),
(4,'judge1','$2b$12$1OB36FVHfeEcpYtUUoywKuW7wauUKab8VO0Ef1N7S229K1OOvi.oq','评审甲','JUDGE'),
(5,'judge2','$2b$12$1OB36FVHfeEcpYtUUoywKuW7wauUKab8VO0Ef1N7S229K1OOvi.oq','评审乙','JUDGE');
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES
(1,1,'seed-cover-0.png','COVER',24629),
(2,1,'seed-cover-1.png','COVER',21071),
(3,1,'seed-cover-2.png','COVER',26374),
(4,1,'seed-cover-3.png','COVER',28210),
(5,1,'seed-cover-4.png','COVER',23685),
(6,1,'seed-cover-5.png','COVER',27873),
(7,3,'seed-work-2-0.png','WORK',26374),
(8,3,'seed-work-3-0.png','WORK',28210),
(9,2,'seed-work-3-1.png','WORK',28210);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES
(1,'城市共生 · 公益海报征集','公益','围绕赛事主题，以图形、文字与色彩建立原创表达。可个人投稿或2—4人组队，团队由队长统一提交。PNG/JPEG不超过8 MB。通过审核的作品由两位评委独立评分，同分并列；正式发布后公开结果与奖项。','2026-12-04 18:00:00',1,'OPEN',1),
(2,'字里江南 · 字体设计季','字体','围绕赛事主题，以图形、文字与色彩建立原创表达。可个人投稿或2—4人组队，团队由队长统一提交。PNG/JPEG不超过8 MB。通过审核的作品由两位评委独立评分，同分并列；正式发布后公开结果与奖项。','2026-12-07 18:00:00',2,'OPEN',0),
(3,'绿色回响 · 可持续视觉','公益','围绕赛事主题，以图形、文字与色彩建立原创表达。可个人投稿或2—4人组队，团队由队长统一提交。PNG/JPEG不超过8 MB。通过审核的作品由两位评委独立评分，同分并列；正式发布后公开结果与奖项。','2026-11-18 18:00:00',3,'JUDGING',0),
(4,'光影之间 · 影像海报展','影像','围绕赛事主题，以图形、文字与色彩建立原创表达。可个人投稿或2—4人组队，团队由队长统一提交。PNG/JPEG不超过8 MB。通过审核的作品由两位评委独立评分，同分并列；正式发布后公开结果与奖项。','2026-11-18 18:00:00',4,'PUBLISHED',0),
(5,'校园新声 · 青年创意计划','校园','围绕赛事主题，以图形、文字与色彩建立原创表达。可个人投稿或2—4人组队，团队由队长统一提交。PNG/JPEG不超过8 MB。通过审核的作品由两位评委独立评分，同分并列；正式发布后公开结果与奖项。','2026-12-16 18:00:00',5,'OPEN',0),
(6,'纸上山海 · 文化海报设计','文化','围绕赛事主题，以图形、文字与色彩建立原创表达。可个人投稿或2—4人组队，团队由队长统一提交。PNG/JPEG不超过8 MB。通过审核的作品由两位评委独立评分，同分并列；正式发布后公开结果与奖项。','2026-12-19 18:00:00',6,'OPEN',0);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES
(1,5,2,'观形共创','A1B2C3D4E5F60718');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES
(1,5,2),
(1,5,3);
INSERT INTO entries(id,competition_id,user_id) VALUES
(1,3,3),
(2,4,3),
(3,4,2);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,award_label) VALUES
(1,1,'共生的呼吸','通过重复的圆形表达生态之间的联系。',7,'APPROVED','虚构初始化作品，预置通过以展示评审任务。',''),
(2,2,'在光中相遇','以几何图形和明暗对比呈现空间节奏。',8,'APPROVED','虚构初始化作品。','一等奖'),
(3,3,'光的切面','以重复与方向变化呈现光的结构。',9,'APPROVED','虚构初始化作品。','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES
(1,1,4),
(2,1,5),
(3,2,4),
(4,2,5),
(5,3,4),
(6,3,5);
INSERT INTO reviews(assignment_id,score,comment) VALUES
(3,92,'构图完整，主题表达清楚。'),
(4,92,'视觉层级明确。'),
(5,88,'图形语言具有一致性。'),
(6,88,'作品完成度较好。');
INSERT INTO competition_results(competition_id,work_id,average_score,rank_no,award_label) VALUES
(4,2,92,1,'一等奖'),
(4,3,88,2,'二等奖');
INSERT INTO announcements(competition_id,title,content,published,author_id) VALUES
(1,'创作与投稿须知','欢迎围绕城市共生主题提交原创海报。团队投稿前请核对成员名单，提交后名单锁定。',1,1),
(5,'团队共创说明','2—4人组成一队，由队长统一提交作品，所有成员可以查看团队成绩。',1,1);
COMMIT;
