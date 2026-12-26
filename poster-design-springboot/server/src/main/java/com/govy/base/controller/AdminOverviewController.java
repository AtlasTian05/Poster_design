package com.govy.base.controller;

import com.govy.base.mapper.Database;
import com.govy.base.service.Identity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/overview")
public class AdminOverviewController {
    private final Database db;
    private final Identity identity;

    public AdminOverviewController(Database db, Identity identity) {
        this.db = db;
        this.identity = identity;
    }

    @GetMapping
    public Map<String, Object> overview() {
        identity.role("ADMIN");
        return Map.of(
                "today", LocalDate.now().toString(),
                "totals", db.one("""
                    SELECT (SELECT COUNT(*) FROM users) users, (SELECT COUNT(*) FROM competitions) competitions,
                           (SELECT COUNT(*) FROM teams) teams, (SELECT COUNT(*) FROM works) works,
                           (SELECT COUNT(*) FROM competition_results WHERE award_label<>'') awards,
                           (SELECT COUNT(*) FROM announcements WHERE published=1) announcements,
                           (SELECT COUNT(*) FROM platform_news WHERE published=1) news
                    """),
                "statuses", db.list("SELECT status,COUNT(*) total FROM competitions GROUP BY status ORDER BY status"),
                "accountRoles", db.list("SELECT role,COUNT(*) total FROM users GROUP BY role ORDER BY role"),
                "categories", db.list("SELECT category,COUNT(*) total FROM competitions GROUP BY category ORDER BY total DESC,category"),
                "upcoming", db.list("""
                    SELECT c.id,c.title,c.category,DATE_FORMAT(c.deadline,'%Y-%m-%dT%H:%i:%s') deadline,
                           (SELECT COUNT(*) FROM entries e WHERE e.competition_id=c.id) entry_count
                    FROM competitions c WHERE c.status='OPEN' AND c.deadline>=NOW()
                    ORDER BY c.deadline,c.id LIMIT 5
                    """),
                "scoreBands", db.list("""
                    SELECT FLOOR(LEAST(r.average_score,99.99)/10)*10 AS band,COUNT(*) total
                    FROM competition_results r JOIN competitions c ON c.id=r.competition_id
                    WHERE c.status='PUBLISHED' GROUP BY band ORDER BY band
                    """),
                "activity", db.list("""
                    SELECT DATE_FORMAT(day,'%Y-%m-%d') date,kind,total FROM (
                        SELECT DATE(created_at) day,'USERS' kind,COUNT(*) total FROM users
                        WHERE created_at>=CURRENT_DATE-INTERVAL 13 DAY GROUP BY DATE(created_at)
                        UNION ALL
                        SELECT DATE(created_at),'TEAMS',COUNT(*) FROM teams
                        WHERE created_at>=CURRENT_DATE-INTERVAL 13 DAY GROUP BY DATE(created_at)
                        UNION ALL
                        SELECT DATE(created_at),'WORKS',COUNT(*) FROM entries
                        WHERE created_at>=CURRENT_DATE-INTERVAL 13 DAY GROUP BY DATE(created_at)
                    ) counts ORDER BY day,kind
                    """),
                "popularWorks", db.list("""
                    SELECT w.id,w.title,COUNT(l.user_id) likes
                    FROM competition_results r JOIN competitions c ON c.id=r.competition_id
                    JOIN works w ON w.id=r.work_id JOIN work_likes l ON l.work_id=w.id
                    WHERE c.status='PUBLISHED' AND w.audit_status='APPROVED'
                    GROUP BY w.id,w.title ORDER BY likes DESC,w.id LIMIT 5
                    """)
        );
    }
}
