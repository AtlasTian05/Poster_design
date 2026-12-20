-- MySQL 8. Apply after migrate-v4-discovery.sql on an existing installation.
-- All changes are additive. The same definitions are included in schema.sql.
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
 advisor VARCHAR(80) NOT NULL DEFAULT '',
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
 published TINYINT NOT NULL DEFAULT 0,
 published_at DATETIME NULL,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_platform_news_publication(published,published_at,id),
 FOREIGN KEY(author_id) REFERENCES users(id)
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

-- Capture the current roster of awards published before this upgrade.
INSERT INTO award_certificates(result_id,recipient_names)
SELECT r.id,COALESCE((SELECT GROUP_CONCAT(m.display_name ORDER BY tm.joined_at,m.id SEPARATOR '、')
        FROM team_members tm JOIN users m ON m.id=tm.user_id WHERE tm.team_id=e.team_id),u.display_name)
FROM competition_results r JOIN competitions c ON c.id=r.competition_id
JOIN works w ON w.id=r.work_id JOIN entries e ON e.id=w.entry_id JOIN users u ON u.id=e.user_id
WHERE c.status='PUBLISHED' AND r.award_label<>''
  AND NOT EXISTS(SELECT 1 FROM award_certificates cert WHERE cert.result_id=r.id);
