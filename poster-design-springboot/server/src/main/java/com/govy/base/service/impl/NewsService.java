package com.govy.base.service.impl;

import com.govy.base.mapper.Database;
import com.govy.base.service.FileStorageService;
import com.govy.base.service.Identity;
import com.govy.model.Requests.NewsArticle;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static com.govy.common.BusinessException.require;

@Service
public class NewsService {
    private static final int PAGE_SIZE = 12;
    private final Database db;
    private final Identity identity;
    private final FileStorageService files;

    public NewsService(Database db, Identity identity, FileStorageService files) {
        this.db = db;
        this.identity = identity;
        this.files = files;
    }

    public Map<String, Object> articles(int page, boolean admin) {
        if (admin) identity.role("ADMIN");
        String from = admin ? " FROM platform_news" : " FROM platform_news WHERE published=1";
        String sort = admin ? "updated_at" : "published_at";
        String summary = admin ? "" : ",LEFT(content,180) AS summary";
        var items = db.list("SELECT id,title,published,published_at,updated_at,cover_id" + summary + from + " ORDER BY " + sort
                + " DESC,id DESC LIMIT 12 OFFSET #{offset}", "offset", (page - 1) * PAGE_SIZE);
        return Map.of("items", items, "total", db.count("SELECT COUNT(*)" + from), "pageSize", PAGE_SIZE);
    }

    public Map<String, Object> article(long id, boolean admin) {
        if (admin) identity.role("ADMIN");
        var row = db.one("SELECT id,title,content,published,published_at,cover_id FROM platform_news WHERE id=#{id}"
                + (admin ? "" : " AND published=1"), "id", id);
        require(row != null, 404, "新闻尚未发布或不存在");
        return row;
    }

    public Map<String, Object> announcements(int page) {
        String from = """
             FROM announcements a JOIN competitions c ON c.id=a.competition_id
             WHERE a.published=1 AND c.status<>'DRAFT'
             """;
        var items = db.list("SELECT a.id,a.title,a.competition_id,a.updated_at,c.title competition_title,c.cover_id,LEFT(a.content,180) AS summary " + from
                + " ORDER BY a.updated_at DESC,a.id DESC LIMIT 12 OFFSET #{offset}", "offset", (page - 1) * PAGE_SIZE);
        return Map.of("items", items, "total", db.count("SELECT COUNT(*) " + from), "pageSize", PAGE_SIZE);
    }

    public Map<String, Object> announcement(long id) {
        var row = db.one("""
             SELECT a.id,a.title,a.content,a.competition_id,a.updated_at,c.title competition_title,c.cover_id
             FROM announcements a JOIN competitions c ON c.id=a.competition_id
             WHERE a.id=#{id} AND a.published=1 AND c.status<>'DRAFT'
             """, "id", id);
        require(row != null, 404, "公告尚未发布或不存在");
        return row;
    }

    @Transactional
    public long save(Long id, NewsArticle input) {
        identity.role("ADMIN");
        int published = input.published() ? 1 : 0;
        Long cover = input.coverId();
        if (id == null) {
            if (cover != null) files.own(cover, identity.id(), "COVER");
            return db.insert("""
                 INSERT INTO platform_news(title,content,author_id,published,published_at,cover_id)
                 VALUES(#{title},#{content},#{uid},#{published},IF(#{published}=1,NOW(),NULL),#{cover})
                 """, "title", input.title().trim(), "content", input.content().trim(), "cover", cover,
                 "uid", identity.id(), "published", published);
        }
        var current = db.one("SELECT id,cover_id FROM platform_news WHERE id=#{id} FOR UPDATE", "id", id);
        require(current != null, 404, "新闻不存在");
        Long currentCover = current.get("cover_id") instanceof Number number ? number.longValue() : null;
        if (cover != null && !cover.equals(currentCover)) files.own(cover, identity.id(), "COVER");
        if (cover == null && !Boolean.TRUE.equals(input.clearCover())) cover = currentCover;
        db.exec("""
             UPDATE platform_news SET title=#{title},content=#{content},
             published_at=IF(#{published}=1,COALESCE(published_at,NOW()),NULL),published=#{published},cover_id=#{cover}
             WHERE id=#{id}
             """, "title", input.title().trim(), "content", input.content().trim(), "published", published, "cover", cover, "id", id);
        return id;
    }

    @Transactional
    public void remove(long id) {
        identity.role("ADMIN");
        var row = db.one("SELECT published FROM platform_news WHERE id=#{id} FOR UPDATE", "id", id);
        require(row != null, 404, "新闻不存在");
        require(Database.id(row, "published") == 0, 409, "请先撤回新闻");
        db.exec("DELETE FROM platform_news WHERE id=#{id}", "id", id);
    }
}
