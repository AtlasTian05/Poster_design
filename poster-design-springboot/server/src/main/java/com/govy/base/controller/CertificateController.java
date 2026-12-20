package com.govy.base.controller;

import com.govy.base.mapper.Database;
import com.govy.base.service.Identity;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static com.govy.common.BusinessException.require;

@RestController
@RequestMapping("/api/me/certificates")
public class CertificateController {
    private static final String VISIBLE_AWARDS = """
        SELECT w.id work_id,r.id result_id,r.award_label,r.average_score,r.rank_no,r.published_at,
               c.id competition_id,c.title competition_title,w.title work_title,t.name team_name,
               COALESCE(cert.recipient_names,
                 (SELECT GROUP_CONCAT(m.username ORDER BY tm.joined_at,m.id SEPARATOR '、')
                  FROM team_members tm JOIN users m ON m.id=tm.user_id WHERE tm.team_id=e.team_id),
                 u.username) recipient_names
        FROM competition_results r JOIN competitions c ON c.id=r.competition_id
        JOIN works w ON w.id=r.work_id JOIN entries e ON e.id=w.entry_id
        JOIN users u ON u.id=e.user_id LEFT JOIN teams t ON t.id=e.team_id
        LEFT JOIN award_certificates cert ON cert.result_id=r.id
        WHERE c.status='PUBLISHED' AND r.award_label<>''
          AND (e.user_id=#{uid} OR EXISTS(SELECT 1 FROM team_members m WHERE m.team_id=e.team_id AND m.user_id=#{uid}))
        """;
    private final Database db;
    private final Identity identity;

    public CertificateController(Database db, Identity identity) {
        this.db = db;
        this.identity = identity;
    }

    @GetMapping
    public List<Map<String, Object>> certificates() {
        identity.role("PARTICIPANT");
        return db.list(VISIBLE_AWARDS + " ORDER BY r.published_at DESC,r.id DESC", "uid", identity.id());
    }

    @GetMapping("/{work}/download")
    public ResponseEntity<byte[]> download(@PathVariable long work) {
        identity.role("PARTICIPANT");
        var row = db.one(VISIBLE_AWARDS + " AND w.id=#{work}", "uid", identity.id(), "work", work);
        require(row != null, 404, "证书不存在或不属于当前账号");
        String number = "JX-" + row.get("result_id");
        String svg = """
            <svg xmlns="http://www.w3.org/2000/svg" width="1200" height="800" viewBox="0 0 1200 800" role="img" aria-label="海报竞赛电子获奖证书">
              <rect width="1200" height="800" fill="#faf7f1"/>
              <rect x="35" y="35" width="1130" height="730" fill="none" stroke="#862940" stroke-width="3"/>
              <rect x="48" y="48" width="1104" height="704" fill="none" stroke="#cabeab"/>
              <g font-family="'Noto Sans CJK SC','Microsoft YaHei','PingFang SC',sans-serif" text-anchor="middle" fill="#272321">
                <text x="600" y="147" font-size="25" fill="#862940">见形 · 高校海报设计竞赛</text>
                <text x="600" y="235" font-size="58" font-weight="700">获奖证书</text>
                %s
                %s
                %s
                %s
                <text x="600" y="640" font-size="22">第 %s 名 · 平均分 %s</text>
                <text x="600" y="697" font-size="18" fill="#62584f">证书编号 %s · 结果发布 %s</text>
              </g>
            </svg>
            """.formatted(line(row.get("recipient_names"), 330, 38, 25),
                line(row.get("competition_title"), 410, 29, 33),
                line("作品《" + row.get("work_title") + "》", 470, 27, 36),
                line(row.get("award_label"), 560, 48, 20), row.get("rank_no"), row.get("average_score"),
                number, escape(row.get("published_at").toString().substring(0, 10)));
        return ResponseEntity.ok()
                .contentType(new MediaType("image", "svg+xml", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(number + ".svg").build().toString())
                .body(svg.getBytes(StandardCharsets.UTF_8));
    }

    private static String line(Object text, int y, int size, int limit) {
        String value = text.toString();
        String fit = value.codePointCount(0, value.length()) > limit ? " textLength='980' lengthAdjust='spacingAndGlyphs'" : "";
        return "<text x='600' y='" + y + "' font-size='" + size + "'" + fit + ">" + escape(value) + "</text>";
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
