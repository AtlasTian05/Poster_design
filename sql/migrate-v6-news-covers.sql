-- Apply after migrate-v5-feature-parity.sql on an existing database.
SET @add_news_cover = IF(
    EXISTS(SELECT 1 FROM information_schema.columns
           WHERE table_schema = DATABASE() AND table_name = 'platform_news' AND column_name = 'cover_id'),
    'DO 0',
    'ALTER TABLE platform_news ADD COLUMN cover_id BIGINT NULL, ADD CONSTRAINT fk_platform_news_cover FOREIGN KEY (cover_id) REFERENCES stored_files(id) ON DELETE SET NULL'
);
PREPARE news_cover_migration FROM @add_news_cover;
EXECUTE news_cover_migration;
DEALLOCATE PREPARE news_cover_migration;
