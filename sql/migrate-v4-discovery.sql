-- Non-destructive migration. Back up the database before applying.
SET NAMES utf8mb4;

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
