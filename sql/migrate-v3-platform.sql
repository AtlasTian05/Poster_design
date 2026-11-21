-- Apply once to a v2 database after migrate-v2-teams.sql. Back up first.
ALTER TABLE competitions ADD COLUMN featured TINYINT NOT NULL DEFAULT 0;
ALTER TABLE works
 ADD COLUMN audit_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
 ADD COLUMN audit_comment VARCHAR(500) NOT NULL DEFAULT '',
 ADD COLUMN audited_by BIGINT NULL,
 ADD COLUMN audited_at DATETIME NULL,
 ADD COLUMN award_label VARCHAR(40) NOT NULL DEFAULT '',
 ADD CONSTRAINT chk_work_audit CHECK(audit_status IN ('PENDING','APPROVED','REJECTED')),
 ADD CONSTRAINT fk_work_auditor FOREIGN KEY(audited_by) REFERENCES users(id);
-- Existing entries predate the audit workflow; preserve their eligibility.
UPDATE works SET audit_status='APPROVED';
ALTER TABLE competition_results ADD COLUMN award_label VARCHAR(40) NOT NULL DEFAULT '';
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
