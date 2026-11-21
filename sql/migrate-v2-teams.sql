-- Existing v2 database migration; apply once, with backup.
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
ALTER TABLE entries ADD COLUMN team_id BIGINT NULL, ADD UNIQUE KEY uq_entry_team(team_id), ADD CONSTRAINT fk_entry_team FOREIGN KEY(team_id,competition_id) REFERENCES teams(id,competition_id);
