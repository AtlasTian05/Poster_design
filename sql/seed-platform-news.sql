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
