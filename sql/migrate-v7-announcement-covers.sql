-- Apply after migrate-v6-news-covers.sql. Existing announcements keep their content and status.
SET @add_announcement_cover = IF(
    EXISTS(SELECT 1 FROM information_schema.columns
           WHERE table_schema = DATABASE() AND table_name = 'announcements' AND column_name = 'cover_id'),
    'DO 0',
    'ALTER TABLE announcements ADD COLUMN cover_id BIGINT NULL, ADD CONSTRAINT fk_announcements_cover FOREIGN KEY (cover_id) REFERENCES stored_files(id) ON DELETE SET NULL'
);
PREPARE announcement_cover_migration FROM @add_announcement_cover;
EXECUTE announcement_cover_migration;
DEALLOCATE PREPARE announcement_cover_migration;
