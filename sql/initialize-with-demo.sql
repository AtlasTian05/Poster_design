-- FICTIONAL LOCAL DEMO ONLY. Import only into an EMPTY database.
-- PUBLIC demo password for every fixture account: JianxingDemo!2026
-- Never use this password in production. Copy seed-files/* into APP_STORAGE; APP_SEED=false.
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

START TRANSACTION;
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(1,'admin','赛事管理','ADMIN','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(2,'student','山禾','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(3,'student2','青石','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(4,'judge1','评审甲','JUDGE','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(5,'judge2','评审乙','JUDGE','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(6,'demo_artist01','林间','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(7,'demo_artist02','知夏','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(8,'demo_artist03','云川','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(9,'demo_artist04','南星','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(10,'demo_artist05','听澜','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(11,'demo_artist06','序白','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(12,'demo_artist07','映禾','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(13,'demo_artist08','书遥','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(14,'demo_artist09','星野','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(15,'demo_artist10','见山','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(16,'demo_artist11','栖迟','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(17,'demo_artist12','远舟','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(18,'demo_artist13','鹿鸣','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(19,'demo_artist14','拾青','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(20,'demo_artist15','望舒','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(21,'demo_artist16','初晴','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(22,'demo_artist17','木棉','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(23,'demo_artist18','时雨','PARTICIPANT','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(24,'demo_judge3','文字与版式评审','JUDGE','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO users(id,username,display_name,role,password_hash) VALUES(25,'demo_judge4','图形与叙事评审','JUDGE','$2b$12$VEOhcakhdBVMaMPKmeX/B.gIratrzeWNCL2uoVItOxk9k1GLo1RsO');
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(1,1,'catalog-cover-01.png','COVER',264001);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(1,'城市共生 · 公益海报征集','公益','把步行、骑行与街角绿地串成一张共同生活的网络。以一个具体的城市公共空间为切入口，表现不同年龄、能力与生活方式的人如何平等共享城市。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-17 18:00:00',1,'OPEN',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(1,1,2,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(2,2,'catalog-work-01.png','WORK',15698);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(1,1,'共生的切面','《共生的切面》回应“城市共生”的创作主题。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。',2,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(1,1,'创作与投稿须知 · 城市共生','把步行、骑行与街角绿地串成一张共同生活的网络。以一个具体的城市公共空间为切入口，表现不同年龄、能力与生活方式的人如何平等共享城市。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(2,1,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(3,1,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(3,1,'catalog-cover-02.png','COVER',144963);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(2,'字里江南 · 字体设计季','字体','从桥、窗、船、雨与街巷的形态提炼汉字笔画。作品须包含原创标题字及其在海报上的应用，并在说明中交代字形构造和阅读顺序。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-20 18:00:00',3,'OPEN',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(2,2,2,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(4,2,'catalog-work-02.png','WORK',15093);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(2,2,'江南的留白','《江南的留白》回应“字里江南”的创作主题。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。',4,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(4,2,'创作与投稿须知 · 字里江南','从桥、窗、船、雨与街巷的形态提炼汉字笔画。作品须包含原创标题字及其在海报上的应用，并在说明中交代字形构造和阅读顺序。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(5,2,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(6,2,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(5,1,'catalog-cover-03.png','COVER',280944);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(3,'绿色回响 · 可持续视觉','公益','围绕循环材料与低碳生活，将难以感知的资源消耗转化为可以理解的日常视觉。避免空泛口号，选择修补、回收或减少一次性用品中的一个场景。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-01 18:00:00',5,'PUBLISHED',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(3,3,3,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(6,3,'catalog-work-03.png','WORK',21768);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(3,3,'共生的呼吸','《共生的呼吸》回应“绿色回响”的创作主题。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。',6,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(1,3,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(1,1,92.5,'《共生的呼吸》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(2,3,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(2,2,91.5,'《共生的呼吸》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(1,3,3,92,1,'一等奖');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(7,3,'创作与投稿须知 · 绿色回响','围绕循环材料与低碳生活，将难以感知的资源消耗转化为可以理解的日常视觉。避免空泛口号，选择修补、回收或减少一次性用品中的一个场景。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(8,3,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(9,3,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(7,1,'catalog-cover-04.png','COVER',268428);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(4,'光影之间 · 影像海报展','影像','以自然光、投影或反射记录日常空间中的时间变化。可使用原创摄影与图形拼贴，强调影像来源、明暗关系与视觉叙事，不接受他人摄影直接套字。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-01 18:00:00',7,'PUBLISHED',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(4,4,3,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(8,3,'catalog-work-04.png','WORK',15680);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(4,4,'在光中相遇','《在光中相遇》回应“光影之间”的创作主题。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。',8,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(3,4,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(3,3,92.5,'《在光中相遇》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(4,4,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(4,4,91.5,'《在光中相遇》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(2,4,4,92,1,'一等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(5,4,2,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(9,2,'catalog-work-05.png','WORK',17223);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(5,5,'光的切面','《光的切面》回应“光影之间”的创作主题。将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。',9,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(5,5,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(5,5,88.5,'《光的切面》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(6,5,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(6,6,87.5,'《光的切面》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(3,4,5,88,2,'二等奖');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(10,4,'创作与投稿须知 · 光影之间','以自然光、投影或反射记录日常空间中的时间变化。可使用原创摄影与图形拼贴，强调影像来源、明暗关系与视觉叙事，不接受他人摄影直接套字。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(11,4,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(12,4,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(10,1,'catalog-cover-05.png','COVER',158862);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(5,'校园新声 · 青年创意计划','校园','从图书馆、社团、运动场或宿舍公共空间出发，表达一种可实施的校园生活改进。用清晰的视觉叙事呈现问题、行动与改变。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-29 18:00:00',10,'OPEN',0);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(13,5,'创作与投稿须知 · 校园新声','从图书馆、社团、运动场或宿舍公共空间出发，表达一种可实施的校园生活改进。用清晰的视觉叙事呈现问题、行动与改变。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(14,5,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(15,5,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(11,1,'catalog-cover-06.png','COVER',180870);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(6,'纸上山海 · 文化海报设计','文化','以地方地貌、民间纹样或口述故事为素材，重新组织传统文化与当代阅读之间的关系。请在说明中标注参考线索，避免照搬现有文创图案。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2027-01-01 18:00:00',11,'OPEN',1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(16,6,'创作与投稿须知 · 纸上山海','以地方地貌、民间纹样或口述故事为素材，重新组织传统文化与当代阅读之间的关系。请在说明中标注参考线索，避免照搬现有文创图案。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(17,6,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(18,6,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(12,1,'catalog-cover-07.png','COVER',182570);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(7,'共创未来 · 青年视觉设计赛','校园','以未来校园为主题完成一张可被讨论、被使用的视觉提案。欢迎个人创作与团队合作，说明须区分创意来源、图形推演与最终应用。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-03 18:00:00',12,'PUBLISHED',0);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES(1,7,6,'观形共创','0000000700000001');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(1,7,6);
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(1,7,7);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(6,7,6,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(13,6,'catalog-work-06.png','WORK',19879);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(6,6,'未来的共同切面','《未来的共同切面》回应“共创未来”的创作主题。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。',13,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(7,6,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(7,7,92.5,'《未来的共同切面》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(8,6,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(8,8,91.5,'《未来的共同切面》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(4,7,6,92,1,'一等奖');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(19,7,'创作与投稿须知 · 共创未来','以未来校园为主题完成一张可被讨论、被使用的视觉提案。欢迎个人创作与团队合作，说明须区分创意来源、图形推演与最终应用。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(20,7,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(21,7,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(14,1,'catalog-cover-08.png','COVER',250236);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(8,'节气有形 · 东方时序海报季','文化','从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报。避免二十四节气符号堆叠，突出时间、感官与地域经验的联系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-11-24 18:00:00',14,'PUBLISHED',0);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES(2,8,9,'节气创作组','0000000800000001');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(2,8,9);
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(2,8,18);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(7,8,9,2);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(15,9,'catalog-work-07.png','WORK',20621);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(7,7,'白露落在纸上','《白露落在纸上》从“从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第8组主题视觉的独立构图，不复用赛事封面。',15,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(9,7,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(9,9,94.89,'《白露落在纸上》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(10,7,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(10,10,93.89,'《白露落在纸上》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(5,8,7,94.39,1,'一等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(8,8,10,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(16,10,'catalog-work-08.png','WORK',20583);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(8,8,'春分的两种尺度','《春分的两种尺度》从“从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第8组主题视觉的独立构图，不复用赛事封面。',16,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(11,8,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(11,11,92.79,'《春分的两种尺度》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(12,8,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(12,12,91.79,'《春分的两种尺度》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(6,8,8,92.29,2,'二等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(9,8,11,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(17,11,'catalog-work-09.png','WORK',15597);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(9,9,'夏至未央','《夏至未央》从“从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第8组主题视觉的独立构图，不复用赛事封面。',17,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','三等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(13,9,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(13,13,90.69,'《夏至未央》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(14,9,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(14,14,89.69,'《夏至未央》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(7,8,9,90.19,3,'三等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(10,8,12,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(18,12,'catalog-work-10.png','WORK',17919);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(10,10,'霜降之前的红','《霜降之前的红》从“从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第8组主题视觉的独立构图，不复用赛事封面。',18,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(15,10,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(15,15,88.59,'《霜降之前的红》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(16,10,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(16,16,87.59,'《霜降之前的红》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(8,8,10,88.09,4,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(11,8,13,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(19,13,'catalog-work-11.png','WORK',22371);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(11,11,'冬藏一束光','《冬藏一束光》从“从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报”出发。将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。本作品采用第8组主题视觉的独立构图，不复用赛事封面。',19,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(17,11,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(17,17,86.49,'《冬藏一束光》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(18,11,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(18,18,85.49,'《冬藏一束光》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(9,8,11,85.99,5,'');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(22,8,'创作与投稿须知 · 节气有形','从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报。避免二十四节气符号堆叠，突出时间、感官与地域经验的联系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(23,8,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(24,8,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(20,1,'catalog-cover-09.png','COVER',223488);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(9,'无障碍的一天 · 包容性设计征集','公益','描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题。注重对比度、可读性和尊重主体的表达，不将残障处境作为猎奇素材。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-11-26 18:00:00',20,'PUBLISHED',1);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES(3,9,12,'无障创作组','0000000900000001');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(3,9,12);
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(3,9,21);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(12,9,12,3);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(21,12,'catalog-work-12.png','WORK',16514);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(12,12,'每一道门都打开','《每一道门都打开》从“描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第9组主题视觉的独立构图，不复用赛事封面。',21,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(19,12,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(19,19,94.66,'《每一道门都打开》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(20,12,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(20,20,93.66,'《每一道门都打开》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(10,9,12,94.16,1,'一等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(13,9,13,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(22,13,'catalog-work-13.png','WORK',19598);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(13,13,'不用声音也能到达','《不用声音也能到达》从“描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第9组主题视觉的独立构图，不复用赛事封面。',22,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(21,13,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(21,21,92.56,'《不用声音也能到达》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(22,13,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(22,22,91.56,'《不用声音也能到达》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(11,9,13,92.06,2,'二等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(14,9,14,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(23,14,'catalog-work-14.png','WORK',18001);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(14,14,'共同的高度','《共同的高度》从“描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第9组主题视觉的独立构图，不复用赛事封面。',23,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','三等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(23,14,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(23,23,90.46,'《共同的高度》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(24,14,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(24,24,89.46,'《共同的高度》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(12,9,14,89.96,3,'三等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(15,9,15,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(24,15,'catalog-work-15.png','WORK',20887);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(15,15,'让路标慢下来','《让路标慢下来》从“描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第9组主题视觉的独立构图，不复用赛事封面。',24,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(25,15,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(25,25,88.36,'《让路标慢下来》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(26,15,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(26,26,87.36,'《让路标慢下来》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(13,9,15,87.86,4,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(16,9,16,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(25,16,'catalog-work-16.png','WORK',21009);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(16,16,'城市没有旁观者','《城市没有旁观者》从“描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题”出发。将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。本作品采用第9组主题视觉的独立构图，不复用赛事封面。',25,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(27,16,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(27,27,86.26,'《城市没有旁观者》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(28,16,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(28,28,85.26,'《城市没有旁观者》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(14,9,16,85.76,5,'');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(25,9,'创作与投稿须知 · 无障碍的一天','描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题。注重对比度、可读性和尊重主体的表达，不将残障处境作为猎奇素材。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(26,9,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(27,9,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(26,1,'catalog-cover-10.png','COVER',142650);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(10,'字的骨骼 · 实验汉字设计展','字体','将汉字的结构、笔势与空间关系转化为实验性的视觉系统。提交海报同时说明字形推演方法，兼顾识别性与表达性，不以现成字体变形代替原创。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-11-28 18:00:00',26,'PUBLISHED',0);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES(4,10,15,'字的创作组','0000000a00000001');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(4,10,15);
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(4,10,6);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(17,10,15,4);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(27,15,'catalog-work-17.png','WORK',18151);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(17,17,'横竖之间有风','《横竖之间有风》从“将汉字的结构、笔势与空间关系转化为实验性的视觉系统”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第10组主题视觉的独立构图，不复用赛事封面。',27,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(29,17,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(29,29,94.43,'《横竖之间有风》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(30,17,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(30,30,93.43,'《横竖之间有风》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(15,10,17,93.93,1,'一等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(18,10,16,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(28,16,'catalog-work-18.png','WORK',16095);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(18,18,'折笔成山','《折笔成山》从“将汉字的结构、笔势与空间关系转化为实验性的视觉系统”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第10组主题视觉的独立构图，不复用赛事封面。',28,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(31,18,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(31,31,92.33,'《折笔成山》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(32,18,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(32,32,91.33,'《折笔成山》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(16,10,18,91.83,2,'二等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(19,10,17,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(29,17,'catalog-work-19.png','WORK',20507);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(19,19,'一字一座城','《一字一座城》从“将汉字的结构、笔势与空间关系转化为实验性的视觉系统”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第10组主题视觉的独立构图，不复用赛事封面。',29,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','三等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(33,19,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(33,33,90.23,'《一字一座城》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(34,19,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(34,34,89.23,'《一字一座城》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(17,10,19,89.73,3,'三等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(20,10,18,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(30,18,'catalog-work-20.png','WORK',14939);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(20,20,'点的重量','《点的重量》从“将汉字的结构、笔势与空间关系转化为实验性的视觉系统”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第10组主题视觉的独立构图，不复用赛事封面。',30,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(35,20,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(35,35,88.13,'《点的重量》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(36,20,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(36,36,87.13,'《点的重量》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(18,10,20,87.63,4,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(21,10,19,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(31,19,'catalog-work-21.png','WORK',17895);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(21,21,'留白也是笔画','《留白也是笔画》从“将汉字的结构、笔势与空间关系转化为实验性的视觉系统”出发。将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。本作品采用第10组主题视觉的独立构图，不复用赛事封面。',31,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(37,21,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(37,37,86.03,'《留白也是笔画》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(38,21,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(38,38,85.03,'《留白也是笔画》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(19,10,21,85.53,5,'');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(28,10,'创作与投稿须知 · 字的骨骼','将汉字的结构、笔势与空间关系转化为实验性的视觉系统。提交海报同时说明字形推演方法，兼顾识别性与表达性，不以现成字体变形代替原创。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(29,10,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(30,10,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(32,1,'catalog-cover-11.png','COVER',255443);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(11,'蓝色边界 · 海洋保护主题赛','公益','聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题。以因果关系清楚、视觉尺度准确的方式表达人与海洋的联系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-11-30 18:00:00',32,'PUBLISHED',0);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES(5,11,18,'蓝色创作组','0000000b00000001');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(5,11,18);
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(5,11,9);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(22,11,18,5);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(33,18,'catalog-work-22.png','WORK',20720);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(22,22,'潮线之外','《潮线之外》从“聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第11组主题视觉的独立构图，不复用赛事封面。',33,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(39,22,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(39,39,94.2,'《潮线之外》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(40,22,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(40,40,93.2,'《潮线之外》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(20,11,22,93.7,1,'一等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(23,11,19,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(34,19,'catalog-work-23.png','WORK',20652);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(23,23,'一片海的呼吸','《一片海的呼吸》从“聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第11组主题视觉的独立构图，不复用赛事封面。',34,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(41,23,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(41,41,92.1,'《一片海的呼吸》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(42,23,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(42,42,91.1,'《一片海的呼吸》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(21,11,23,91.6,2,'二等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(24,11,20,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(35,20,'catalog-work-24.png','WORK',22520);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(24,24,'漂流物的归途','《漂流物的归途》从“聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第11组主题视觉的独立构图，不复用赛事封面。',35,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','三等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(43,24,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(43,43,90.0,'《漂流物的归途》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(44,24,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(44,44,89.0,'《漂流物的归途》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(22,11,24,89.5,3,'三等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(25,11,21,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(36,21,'catalog-work-25.png','WORK',19446);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(25,25,'把蓝色还给海','《把蓝色还给海》从“聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第11组主题视觉的独立构图，不复用赛事封面。',36,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(45,25,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(45,45,87.9,'《把蓝色还给海》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(46,25,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(46,46,86.9,'《把蓝色还给海》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(23,11,25,87.4,4,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(26,11,22,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(37,22,'catalog-work-26.png','WORK',18495);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(26,26,'浪花不是边界','《浪花不是边界》从“聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题”出发。将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。本作品采用第11组主题视觉的独立构图，不复用赛事封面。',37,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(47,26,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(47,47,85.8,'《浪花不是边界》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(48,26,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(48,48,84.8,'《浪花不是边界》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(24,11,26,85.3,5,'');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(31,11,'创作与投稿须知 · 蓝色边界','聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题。以因果关系清楚、视觉尺度准确的方式表达人与海洋的联系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(32,11,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(33,11,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(38,1,'catalog-cover-12.png','COVER',199495);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(12,'夜行记 · 城市影像创作展','影像','通过原创影像与图形记录夜间城市的光、劳动与公共生活。注意被拍摄者隐私，突出夜间色温、空间层次与叙事节奏。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-02 18:00:00',38,'PUBLISHED',0);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES(6,12,21,'夜行创作组','0000000c00000001');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(6,12,21);
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(6,12,12);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(27,12,21,6);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(39,21,'catalog-work-27.png','WORK',21368);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(27,27,'末班车的灯','《末班车的灯》从“通过原创影像与图形记录夜间城市的光、劳动与公共生活”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第12组主题视觉的独立构图，不复用赛事封面。',39,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(49,27,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(49,49,93.97,'《末班车的灯》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(50,27,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(50,50,92.97,'《末班车的灯》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(25,12,27,93.47,1,'一等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(28,12,22,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(40,22,'catalog-work-28.png','WORK',18377);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(28,28,'路灯下的剧场','《路灯下的剧场》从“通过原创影像与图形记录夜间城市的光、劳动与公共生活”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第12组主题视觉的独立构图，不复用赛事封面。',40,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(51,28,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(51,51,91.87,'《路灯下的剧场》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(52,28,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(52,52,90.87,'《路灯下的剧场》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(26,12,28,91.37,2,'二等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(29,12,23,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(41,23,'catalog-work-29.png','WORK',18469);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(29,29,'夜市的色温','《夜市的色温》从“通过原创影像与图形记录夜间城市的光、劳动与公共生活”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第12组主题视觉的独立构图，不复用赛事封面。',41,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','三等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(53,29,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(53,53,89.77,'《夜市的色温》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(54,29,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(54,54,88.77,'《夜市的色温》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(27,12,29,89.27,3,'三等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(30,12,6,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(42,6,'catalog-work-30.png','WORK',19333);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(30,30,'窗口里的星河','《窗口里的星河》从“通过原创影像与图形记录夜间城市的光、劳动与公共生活”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第12组主题视觉的独立构图，不复用赛事封面。',42,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(55,30,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(55,55,87.67,'《窗口里的星河》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(56,30,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(56,56,86.67,'《窗口里的星河》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(28,12,30,87.17,4,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(31,12,7,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(43,7,'catalog-work-31.png','WORK',21310);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(31,31,'凌晨四点的街角','《凌晨四点的街角》从“通过原创影像与图形记录夜间城市的光、劳动与公共生活”出发。将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。本作品采用第12组主题视觉的独立构图，不复用赛事封面。',43,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(57,31,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(57,57,85.57,'《凌晨四点的街角》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(58,31,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(58,58,84.57,'《凌晨四点的街角》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(29,12,31,85.07,5,'');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(34,12,'创作与投稿须知 · 夜行记','通过原创影像与图形记录夜间城市的光、劳动与公共生活。注意被拍摄者隐私，突出夜间色温、空间层次与叙事节奏。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(35,12,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(36,12,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(44,1,'catalog-cover-13.png','COVER',92269);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(13,'校园印记 · 毕业视觉设计赛','校园','围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品。拒绝批量模板，展示叙事与视觉形式之间的关系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-04 18:00:00',44,'PUBLISHED',0);
INSERT INTO teams(id,competition_id,captain_id,name,invite_code) VALUES(7,13,6,'校园创作组','0000000d00000001');
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(7,13,6);
INSERT INTO team_members(team_id,competition_id,user_id) VALUES(7,13,15);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(32,13,6,7);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(45,6,'catalog-work-32.png','WORK',20188);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(32,32,'最后一次铃响','《最后一次铃响》从“围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第13组主题视觉的独立构图，不复用赛事封面。',45,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','一等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(59,32,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(59,59,93.74,'《最后一次铃响》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(60,32,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(60,60,92.74,'《最后一次铃响》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(30,13,32,93.24,1,'一等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(33,13,7,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(46,7,'catalog-work-33.png','WORK',17218);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(33,33,'走廊里的四季','《走廊里的四季》从“围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第13组主题视觉的独立构图，不复用赛事封面。',46,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','二等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(61,33,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(61,61,91.64,'《走廊里的四季》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(62,33,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(62,62,90.64,'《走廊里的四季》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(31,13,33,91.14,2,'二等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(34,13,8,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(47,8,'catalog-work-34.png','WORK',15434);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(34,34,'未寄出的明信片','《未寄出的明信片》从“围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第13组主题视觉的独立构图，不复用赛事封面。',47,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','三等奖');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(63,34,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(63,63,89.54,'《未寄出的明信片》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(64,34,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(64,64,88.54,'《未寄出的明信片》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(32,13,34,89.04,3,'三等奖');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(35,13,9,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(48,9,'catalog-work-35.png','WORK',22862);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(35,35,'再走一遍那条路','《再走一遍那条路》从“围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第13组主题视觉的独立构图，不复用赛事封面。',48,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(65,35,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(65,65,87.44,'《再走一遍那条路》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(66,35,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(66,66,86.44,'《再走一遍那条路》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(33,13,35,86.94,4,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(36,13,10,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(49,10,'catalog-work-36.png','WORK',17836);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(36,36,'把青春留在纸边','《把青春留在纸边》从“围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品”出发。将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。本作品采用第13组主题视觉的独立构图，不复用赛事封面。',49,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(67,36,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(67,67,85.34,'《把青春留在纸边》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(68,36,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(68,68,84.34,'《把青春留在纸边》：阅读层次清楚，细节一致。');
INSERT INTO competition_results(id,competition_id,work_id,average_score,rank_no,award_label) VALUES(34,13,36,84.84,5,'');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(37,13,'创作与投稿须知 · 校园印记','围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品。拒绝批量模板，展示叙事与视觉形式之间的关系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(38,13,'评审结果与作品展已开放','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(39,13,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(50,1,'catalog-cover-14.png','COVER',203301);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(14,'非遗新译 · 传统纹样再设计','文化','选择一种民间纹样或工艺语言，分析其结构并作当代转译。作品说明需写清文化背景、参考资料与再设计的差异，不冒充非遗传承人授权。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-13 18:00:00',50,'JUDGING',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(37,14,9,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(51,9,'catalog-work-37.png','WORK',19897);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(37,37,'剪纸里的城市','《剪纸里的城市》从“选择一种民间纹样或工艺语言，分析其结构并作当代转译”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第14组主题视觉的独立构图，不复用赛事封面。',51,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(69,37,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(69,69,93.51,'《剪纸里的城市》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(70,37,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(70,70,92.51,'《剪纸里的城市》：阅读层次清楚，细节一致。');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(38,14,10,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(52,10,'catalog-work-38.png','WORK',20437);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(38,38,'织纹的下一页','《织纹的下一页》从“选择一种民间纹样或工艺语言，分析其结构并作当代转译”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第14组主题视觉的独立构图，不复用赛事封面。',52,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(71,38,4);
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(72,38,5);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(39,14,11,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(53,11,'catalog-work-39.png','WORK',21149);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(39,39,'一笔连接古今','《一笔连接古今》从“选择一种民间纹样或工艺语言，分析其结构并作当代转译”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第14组主题视觉的独立构图，不复用赛事封面。',53,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(73,39,4);
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(74,39,5);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(40,14,12,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(54,12,'catalog-work-40.png','WORK',21229);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(40,40,'纹样会呼吸','《纹样会呼吸》从“选择一种民间纹样或工艺语言，分析其结构并作当代转译”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第14组主题视觉的独立构图，不复用赛事封面。',54,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(75,40,4);
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(76,40,5);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(40,14,'创作与投稿须知 · 非遗新译','选择一种民间纹样或工艺语言，分析其结构并作当代转译。作品说明需写清文化背景、参考资料与再设计的差异，不冒充非遗传承人授权。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(41,14,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(42,14,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(55,1,'catalog-cover-15.png','COVER',80350);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(15,'像素之外 · 数字生活视觉实验','影像','关注屏幕、界面与身体经验之间的关系，通过原创图形表达数字生活中的注意力、连接或边界。强调概念清晰而非单纯技术效果。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-15 18:00:00',55,'JUDGING',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(41,15,12,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(56,12,'catalog-work-41.png','WORK',18342);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(41,41,'关掉通知以后','《关掉通知以后》从“关注屏幕、界面与身体经验之间的关系，通过原创图形表达数字生活中的注意力、连接或边界”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第15组主题视觉的独立构图，不复用赛事封面。',56,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(77,41,4);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(71,77,93.28,'《关掉通知以后》：主题明确，图形完整。');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(78,41,5);
INSERT INTO reviews(id,assignment_id,score,comment) VALUES(72,78,92.28,'《关掉通知以后》：阅读层次清楚，细节一致。');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(42,15,13,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(57,13,'catalog-work-42.png','WORK',18897);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(42,42,'离线的半小时','《离线的半小时》从“关注屏幕、界面与身体经验之间的关系，通过原创图形表达数字生活中的注意力、连接或边界”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第15组主题视觉的独立构图，不复用赛事封面。',57,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(79,42,4);
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(80,42,5);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(43,15,14,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(58,14,'catalog-work-43.png','WORK',21020);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(43,43,'屏幕的另一面','《屏幕的另一面》从“关注屏幕、界面与身体经验之间的关系，通过原创图形表达数字生活中的注意力、连接或边界”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第15组主题视觉的独立构图，不复用赛事封面。',58,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(81,43,4);
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(82,43,5);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(44,15,15,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(59,15,'catalog-work-44.png','WORK',16547);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(44,44,'连接不止一种','《连接不止一种》从“关注屏幕、界面与身体经验之间的关系，通过原创图形表达数字生活中的注意力、连接或边界”出发。以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。本作品采用第15组主题视觉的独立构图，不复用赛事封面。',59,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(83,44,4);
INSERT INTO judge_assignments(id,work_id,judge_id) VALUES(84,44,5);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(43,15,'创作与投稿须知 · 像素之外','关注屏幕、界面与身体经验之间的关系，通过原创图形表达数字生活中的注意力、连接或边界。强调概念清晰而非单纯技术效果。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(44,15,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(45,15,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(60,1,'catalog-cover-16.png','COVER',110013);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(16,'把声音画出来 · 音乐海报计划','文化','选取一段自创节奏、环境声音或已获得授权的音乐，将节奏、音色和停顿转译为视觉结构。说明中解释声音与图形的对应关系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-23 18:00:00',60,'OPEN',1);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(45,16,15,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(61,15,'catalog-work-45.png','WORK',16559);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(45,45,'听见停顿','《听见停顿》从“选取一段自创节奏、环境声音或已获得授权的音乐，将节奏、音色和停顿转译为视觉结构”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第16组主题视觉的独立构图，不复用赛事封面。',61,'PENDING','',NULL,NULL,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(46,16,16,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(62,16,'catalog-work-46.png','WORK',20326);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(46,46,'雨声的形状','《雨声的形状》从“选取一段自创节奏、环境声音或已获得授权的音乐，将节奏、音色和停顿转译为视觉结构”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第16组主题视觉的独立构图，不复用赛事封面。',62,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(47,16,17,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(63,17,'catalog-work-47.png','WORK',20616);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(47,47,'街巷的合奏','《街巷的合奏》从“选取一段自创节奏、环境声音或已获得授权的音乐，将节奏、音色和停顿转译为视觉结构”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第16组主题视觉的独立构图，不复用赛事封面。',63,'REJECTED','演示反馈：请补充原创过程。',1,'2026-12-18 20:36:24','');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(46,16,'创作与投稿须知 · 把声音画出来','选取一段自创节奏、环境声音或已获得授权的音乐，将节奏、音色和停顿转译为视觉结构。说明中解释声音与图形的对应关系。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(47,16,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(48,16,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(64,1,'catalog-cover-17.png','COVER',173902);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(17,'食物不浪费 · 日常公益设计赛','公益','以食堂、家庭厨房或社区餐桌为场景，提出一项减少食物浪费的具体行动。让视觉信息可读、行动建议可执行，避免羞辱性表达。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2026-12-28 18:00:00',64,'OPEN',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(48,17,18,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(65,18,'catalog-work-48.png','WORK',19970);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(48,48,'刚刚好的分量','《刚刚好的分量》从“以食堂、家庭厨房或社区餐桌为场景，提出一项减少食物浪费的具体行动”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第17组主题视觉的独立构图，不复用赛事封面。',65,'PENDING','',NULL,NULL,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(49,17,19,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(66,19,'catalog-work-49.png','WORK',18655);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(49,49,'剩下的不是数字','《剩下的不是数字》从“以食堂、家庭厨房或社区餐桌为场景，提出一项减少食物浪费的具体行动”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第17组主题视觉的独立构图，不复用赛事封面。',66,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(50,17,20,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(67,20,'catalog-work-50.png','WORK',14882);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(50,50,'一餐一世界','《一餐一世界》从“以食堂、家庭厨房或社区餐桌为场景，提出一项减少食物浪费的具体行动”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第17组主题视觉的独立构图，不复用赛事封面。',67,'REJECTED','演示反馈：请补充原创过程。',1,'2026-12-18 20:36:24','');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(49,17,'创作与投稿须知 · 食物不浪费','以食堂、家庭厨房或社区餐桌为场景，提出一项减少食物浪费的具体行动。让视觉信息可读、行动建议可执行，避免羞辱性表达。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(50,17,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(51,17,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(68,1,'catalog-cover-18.png','COVER',144647);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(18,'校园导向 · 友好路线设计赛','校园','围绕新生到校、夜间通行或公共设施寻找设计一张导向主题海报。需要明确路径、地标和阅读顺序，让陌生使用者也能理解。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2027-01-05 18:00:00',68,'OPEN',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(51,18,21,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(69,21,'catalog-work-51.png','WORK',20749);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(51,51,'第一次到达','《第一次到达》从“围绕新生到校、夜间通行或公共设施寻找设计一张导向主题海报”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第18组主题视觉的独立构图，不复用赛事封面。',69,'PENDING','',NULL,NULL,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(52,18,22,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(70,22,'catalog-work-52.png','WORK',18305);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(52,52,'转角就是图书馆','《转角就是图书馆》从“围绕新生到校、夜间通行或公共设施寻找设计一张导向主题海报”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第18组主题视觉的独立构图，不复用赛事封面。',70,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(53,18,23,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(71,23,'catalog-work-53.png','WORK',17277);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(53,53,'沿着光走','《沿着光走》从“围绕新生到校、夜间通行或公共设施寻找设计一张导向主题海报”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第18组主题视觉的独立构图，不复用赛事封面。',71,'REJECTED','演示反馈：请补充原创过程。',1,'2026-12-18 20:36:24','');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(52,18,'创作与投稿须知 · 校园导向','围绕新生到校、夜间通行或公共设施寻找设计一张导向主题海报。需要明确路径、地标和阅读顺序，让陌生使用者也能理解。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(53,18,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(54,18,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(72,1,'catalog-cover-19.png','COVER',93362);
INSERT INTO competitions(id,title,category,description,deadline,cover_id,status,featured) VALUES(19,'留给时间的字 · 书写与字体征集','字体','从手写便签、家书或日常记录中提炼字形特征，设计一组具有情感与结构逻辑的标题字。说明参考来源与原创改造过程。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。','2027-01-12 18:00:00',72,'OPEN',0);
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(54,19,6,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(73,6,'catalog-work-54.png','WORK',20362);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(54,54,'字迹里的温度','《字迹里的温度》从“从手写便签、家书或日常记录中提炼字形特征，设计一组具有情感与结构逻辑的标题字”出发。以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。本作品采用第19组主题视觉的独立构图，不复用赛事封面。',73,'PENDING','',NULL,NULL,'');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(55,19,7,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(74,7,'catalog-work-55.png','WORK',18238);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(55,55,'慢慢写的日子','《慢慢写的日子》从“从手写便签、家书或日常记录中提炼字形特征，设计一组具有情感与结构逻辑的标题字”出发。从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。本作品采用第19组主题视觉的独立构图，不复用赛事封面。',74,'APPROVED','演示审核：主题与格式符合要求。',1,'2026-12-18 20:36:24','');
INSERT INTO entries(id,competition_id,user_id,team_id) VALUES(56,19,8,NULL);
INSERT INTO stored_files(id,owner_id,storage_key,purpose,byte_size) VALUES(75,8,'catalog-work-56.png','WORK',18402);
INSERT INTO works(id,entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(56,56,'一封信的距离','《一封信的距离》从“从手写便签、家书或日常记录中提炼字形特征，设计一组具有情感与结构逻辑的标题字”出发。用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。本作品采用第19组主题视觉的独立构图，不复用赛事封面。',75,'REJECTED','演示反馈：请补充原创过程。',1,'2026-12-18 20:36:24','');
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(55,19,'创作与投稿须知 · 留给时间的字','从手写便签、家书或日常记录中提炼字形特征，设计一组具有情感与结构逻辑的标题字。说明参考来源与原创改造过程。

投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。

评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(56,19,'原创性与团队协作说明','请保留原创过程，团队投稿前核对成员；收藏不会自动报名。',1,1);
INSERT INTO announcements(id,competition_id,title,content,published,author_id) VALUES(57,19,'后续展览安排（草稿）','这是一条未发布的演示公告。',0,1);

-- v5 demo content
INSERT INTO platform_news(title,content,author_id,published,published_at,cover_id)
SELECT '公开作品展开放浏览','作品展汇集已公布赛事的公开作品。可以按类别筛选或搜索作品名，打开作品可查看海报、设计说明和发布结果。',id,1,NOW(),
       NULL FROM users WHERE username='admin';
-- Capture the current roster of awards published before this upgrade.
INSERT INTO award_certificates(result_id,recipient_names)
SELECT r.id,COALESCE((SELECT GROUP_CONCAT(m.display_name ORDER BY tm.joined_at,m.id SEPARATOR '、')
        FROM team_members tm JOIN users m ON m.id=tm.user_id WHERE tm.team_id=e.team_id),u.display_name)
FROM competition_results r JOIN competitions c ON c.id=r.competition_id
JOIN works w ON w.id=r.work_id JOIN entries e ON e.id=w.entry_id JOIN users u ON u.id=e.user_id
WHERE c.status='PUBLISHED' AND r.award_label<>''
  AND NOT EXISTS(SELECT 1 FROM award_certificates cert WHERE cert.result_id=r.id);
COMMIT;

-- Copy the editorial PNG files into APP_STORAGE and apply migrate-v7-announcement-covers.sql first.
-- Registers only the stock assets and fills missing covers on the original published seed announcements.
START TRANSACTION;
SET @editorial_admin = (SELECT id FROM users WHERE username='admin' AND role='ADMIN');
INSERT INTO stored_files(owner_id,storage_key,purpose,byte_size)
SELECT @editorial_admin,media.storage_key,'COVER',media.byte_size
FROM (
    SELECT 'editorial-announcement-01-brief.png' AS storage_key,302847 AS byte_size
    UNION ALL SELECT 'editorial-announcement-01-followup.png',188534
    UNION ALL SELECT 'editorial-announcement-02-brief.png',139668
    UNION ALL SELECT 'editorial-announcement-02-followup.png',218553
    UNION ALL SELECT 'editorial-announcement-03-brief.png',231195
    UNION ALL SELECT 'editorial-announcement-03-followup.png',243173
    UNION ALL SELECT 'editorial-announcement-04-brief.png',260353
    UNION ALL SELECT 'editorial-announcement-04-followup.png',130013
    UNION ALL SELECT 'editorial-announcement-05-brief.png',242652
    UNION ALL SELECT 'editorial-announcement-05-followup.png',170394
    UNION ALL SELECT 'editorial-announcement-06-brief.png',298456
    UNION ALL SELECT 'editorial-announcement-06-followup.png',226668
    UNION ALL SELECT 'editorial-announcement-07-brief.png',246415
    UNION ALL SELECT 'editorial-announcement-07-followup.png',145027
    UNION ALL SELECT 'editorial-announcement-08-brief.png',290273
    UNION ALL SELECT 'editorial-announcement-08-followup.png',277173
    UNION ALL SELECT 'editorial-announcement-09-brief.png',275498
    UNION ALL SELECT 'editorial-announcement-09-followup.png',241256
    UNION ALL SELECT 'editorial-announcement-10-brief.png',173554
    UNION ALL SELECT 'editorial-announcement-10-followup.png',212697
    UNION ALL SELECT 'editorial-announcement-11-brief.png',299726
    UNION ALL SELECT 'editorial-announcement-11-followup.png',249258
    UNION ALL SELECT 'editorial-announcement-12-brief.png',229353
    UNION ALL SELECT 'editorial-announcement-12-followup.png',212752
    UNION ALL SELECT 'editorial-announcement-13-brief.png',307983
    UNION ALL SELECT 'editorial-announcement-13-followup.png',143409
    UNION ALL SELECT 'editorial-announcement-14-brief.png',138795
    UNION ALL SELECT 'editorial-announcement-14-followup.png',188495
    UNION ALL SELECT 'editorial-announcement-15-brief.png',108777
    UNION ALL SELECT 'editorial-announcement-15-followup.png',85845
    UNION ALL SELECT 'editorial-announcement-16-brief.png',263234
    UNION ALL SELECT 'editorial-announcement-16-followup.png',162508
    UNION ALL SELECT 'editorial-announcement-17-brief.png',230615
    UNION ALL SELECT 'editorial-announcement-17-followup.png',182313
    UNION ALL SELECT 'editorial-announcement-18-brief.png',204295
    UNION ALL SELECT 'editorial-announcement-18-followup.png',285766
    UNION ALL SELECT 'editorial-announcement-19-brief.png',241524
    UNION ALL SELECT 'editorial-announcement-19-followup.png',200596
    UNION ALL SELECT 'editorial-news-awards.png',248581
    UNION ALL SELECT 'editorial-news-cross-device.png',169749
    UNION ALL SELECT 'editorial-news-teams.png',176423
    UNION ALL SELECT 'editorial-news-discovery.png',126051
    UNION ALL SELECT 'editorial-news-gallery.png',195045
) media
LEFT JOIN stored_files existing ON existing.storage_key=media.storage_key
WHERE @editorial_admin IS NOT NULL AND existing.id IS NULL;

UPDATE announcements a
JOIN competitions c ON c.id=a.competition_id
JOIN stored_files original ON original.id=c.cover_id
JOIN stored_files cover ON cover.storage_key=CONCAT('editorial-announcement-',
       SUBSTRING(original.storage_key,15,2),
       IF(a.title LIKE '创作与投稿须知 · %','-brief.png','-followup.png'))
SET a.cover_id=cover.id, a.updated_at=a.updated_at
WHERE a.author_id=@editorial_admin AND a.cover_id IS NULL AND a.published=1
  AND original.storage_key REGEXP '^catalog-cover-(0[1-9]|1[0-9])[.]png$'
  AND (a.title=CONCAT('创作与投稿须知 · ',SUBSTRING_INDEX(c.title,' · ',1))
       OR a.title IN ('原创性与团队协作说明','评审结果与作品展已开放'));
COMMIT;

-- Apply to a demo database after creating its tables and administrator.
-- Apply seed-editorial-covers.sql first to register the independent photos.
-- Rerun serially to fill missing content or covers in the stock editorial data.
CREATE TEMPORARY TABLE jianxing_editorial_news (
    title VARCHAR(80) PRIMARY KEY,
    content TEXT NOT NULL,
    cover_key VARCHAR(120) NOT NULL
) DEFAULT CHARACTER SET utf8mb4;

INSERT INTO jianxing_editorial_news (title, content, cover_key) VALUES
    ('评审结果和获奖证书在哪里查看',
     '结果公布后，选手可在「我的参赛」查看作品均分、名次和奖项。获得奖项的选手可打开「我的证书」查看并下载电子证书，团队证书显示该作品发布时记录的成员信息。', 'editorial-news-awards.png'),
    ('手机和电脑可以继续同一场参赛',
     '手机端和浏览器端使用同一账号。外出时可以在手机上查看赛事、收藏和消息，回到电脑后继续完善设计说明。提交前请核对图片和作品标题。', 'editorial-news-cross-device.png'),
    ('团队投稿前请确认成员名单',
     '队长可在赛事详情创建队伍，通过邀请码或定向邀请添加成员。请在投稿前核对成员与指导教师信息。团队由队长统一提交，提交后成员名单锁定。', 'editorial-news-teams.png'),
    ('发现赛事时先看征集状态与截止时间',
     '在「发现赛事」中按类别或状态筛选，打开赛事详情可查看创作主题和投稿要求。收藏适合的赛事，方便稍后回看。赛事开放且未到截止时间时，可以从详情页开始投稿。', 'editorial-news-discovery.png'),
    ('公开作品展开放浏览',
     '作品展汇集已公布赛事的公开作品。可以按类别筛选或搜索作品名，打开作品可查看海报、设计说明和发布结果。', 'editorial-news-gallery.png');

START TRANSACTION;

SET @news_author_id = (
    SELECT id FROM users WHERE role = 'ADMIN' AND enabled = 1
    ORDER BY (username = 'admin') DESC, id LIMIT 1
);

UPDATE platform_news n JOIN jianxing_editorial_news seed ON seed.title=n.title
SET n.content=seed.content, n.updated_at=n.updated_at
WHERE n.title='公开作品展开放浏览'
  AND n.content=CONCAT(seed.content,'站内展示的赛事、作品与奖项为课程样例。');

INSERT INTO platform_news (title, content, author_id, published, published_at, cover_id)
SELECT seed.title, seed.content, @news_author_id, 1, NOW(), cover.id
FROM jianxing_editorial_news seed
LEFT JOIN stored_files cover ON cover.storage_key=seed.cover_key AND cover.purpose='COVER'
WHERE @news_author_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM platform_news existing WHERE existing.title = seed.title);

UPDATE platform_news n
JOIN jianxing_editorial_news seed ON seed.title=n.title AND seed.content=n.content
JOIN stored_files cover ON cover.storage_key=seed.cover_key AND cover.purpose='COVER'
LEFT JOIN stored_files old_cover ON old_cover.id=n.cover_id
SET n.cover_id=cover.id, n.updated_at=n.updated_at
WHERE n.author_id=@news_author_id
  AND (n.cover_id IS NULL OR old_cover.storage_key IN (
      'catalog-cover-04.png','catalog-cover-05.png','catalog-cover-07.png','catalog-cover-10.png','catalog-cover-15.png'));

-- Retire only the unedited placeholder provided by the original demo seed.
UPDATE platform_news
SET published = 0, published_at = NULL
WHERE title = '演示新闻：公开作品展已开放'
  AND content = '本地演示作品展已开放，可浏览已发布作品和获奖结果。'
  AND published = 1
  AND author_id IN (SELECT id FROM users WHERE username = 'admin' AND role = 'ADMIN')
  AND @news_author_id IS NOT NULL;

SET @legacy_footer = '本赛事及投稿为本地课程演示的虚构样例，不代表真实征集活动。';
UPDATE competitions
SET description=TRIM(TRAILING CHAR(10) FROM REPLACE(description,@legacy_footer,''))
WHERE RIGHT(description, CHAR_LENGTH(@legacy_footer))=@legacy_footer;

UPDATE announcements
SET content=TRIM(TRAILING CHAR(10) FROM REPLACE(content,@legacy_footer,'')), updated_at=updated_at
WHERE title LIKE '创作与投稿须知 · %'
  AND RIGHT(content, CHAR_LENGTH(@legacy_footer))=@legacy_footer;

UPDATE announcements
SET content=REPLACE(REPLACE(REPLACE(content,
    '本场为虚构演示赛事。',''),
    '本场虚构演示赛事已完成双评委评分','赛事已完成双评委评分'),
    '，团队投稿前核对成员；收藏不会自动报名。','，团队投稿前核对成员。'), updated_at=updated_at
WHERE title IN ('原创性与团队协作说明','评审结果与作品展已开放')
  AND (content LIKE '本场为虚构演示赛事。%' OR content LIKE '本场虚构演示赛事已完成双评委评分%');

COMMIT;
DROP TEMPORARY TABLE jianxing_editorial_news;
