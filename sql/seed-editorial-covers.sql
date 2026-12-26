-- Copy editorial-*.png and catalog-cover-*.png into APP_STORAGE and apply migrate-v7-announcement-covers.sql first.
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
-- Refresh storage metadata after copying the stock competition covers.
UPDATE stored_files
SET byte_size=CASE storage_key
    WHEN 'catalog-cover-01.png' THEN 264001
    WHEN 'catalog-cover-02.png' THEN 144963
    WHEN 'catalog-cover-03.png' THEN 280944
    WHEN 'catalog-cover-04.png' THEN 268428
    WHEN 'catalog-cover-05.png' THEN 158862
    WHEN 'catalog-cover-06.png' THEN 180870
    WHEN 'catalog-cover-07.png' THEN 182570
    WHEN 'catalog-cover-08.png' THEN 250236
    WHEN 'catalog-cover-09.png' THEN 223488
    WHEN 'catalog-cover-10.png' THEN 142650
    WHEN 'catalog-cover-11.png' THEN 255443
    WHEN 'catalog-cover-12.png' THEN 199495
    WHEN 'catalog-cover-13.png' THEN 92269
    WHEN 'catalog-cover-14.png' THEN 203301
    WHEN 'catalog-cover-15.png' THEN 80350
    WHEN 'catalog-cover-16.png' THEN 110013
    WHEN 'catalog-cover-17.png' THEN 173902
    WHEN 'catalog-cover-18.png' THEN 144647
    WHEN 'catalog-cover-19.png' THEN 93362
    ELSE byte_size END
WHERE purpose='COVER' AND storage_key REGEXP '^catalog-cover-(0[1-9]|1[0-9])[.]png$';

COMMIT;
