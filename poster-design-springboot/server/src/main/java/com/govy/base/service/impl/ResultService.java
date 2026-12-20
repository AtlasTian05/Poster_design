package com.govy.base.service.impl;
import com.govy.base.mapper.Database;import com.govy.base.service.Identity;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.util.*;import java.math.*;import static com.govy.common.BusinessException.require;
@Service public class ResultService {
 private final Database db;private final Identity identity;private final CompetitionServiceImpl competitions;
 public ResultService(Database db,Identity identity,CompetitionServiceImpl competitions){this.db=db;this.identity=identity;this.competitions=competitions;}
 public List<Map<String,Object>> preview(long cid){identity.role("ADMIN");competitions.detail(cid);return ranked(cid);}
 private List<Map<String,Object>> ranked(long cid){var rows=db.list("SELECT w.id work_id,w.title,w.file_id,w.award_label,COALESCE(t.name,u.display_name) display_name,COUNT(DISTINCT a.id) assigned_count,COUNT(r.assignment_id) reviewed_count,ROUND(AVG(r.score),2) average_score FROM works w JOIN entries e ON e.id=w.entry_id JOIN users u ON u.id=e.user_id LEFT JOIN teams t ON t.id=e.team_id LEFT JOIN judge_assignments a ON a.work_id=w.id LEFT JOIN reviews r ON r.assignment_id=a.id WHERE e.competition_id=#{id} AND w.audit_status='APPROVED' GROUP BY w.id,w.title,w.file_id,w.award_label,u.display_name,t.name ORDER BY average_score DESC,w.id","id",cid);int rank=0,i=0;BigDecimal previous=null;for(var row:rows){i++;BigDecimal score=(BigDecimal)row.get("average_score");if(score!=null){if(previous==null||score.compareTo(previous)!=0)rank=i;row.put("rank_no",rank);previous=score;}}return rows;}
 @Transactional
 public int applyAwardRules(long cid) {
  var rows = readyResults(cid);
  int first = (rows.size() + 9) / 10;
  int second = first + (rows.size() * 15 + 99) / 100;
  int third = second + (rows.size() + 4) / 5;
  for (var row : rows) {
   long rank = Database.id(row, "rank_no");
   String label = rank <= first ? "一等奖" : rank <= second ? "二等奖" : rank <= third ? "三等奖" : "";
   db.exec("UPDATE works SET award_label=#{label} WHERE id=#{id}", "label", label, "id", row.get("work_id"));
  }
  return rows.size();
 }

 @Transactional
 public void publish(long cid) {
  for (var row : readyResults(cid)) {
   long resultId = db.insert("""
       INSERT INTO competition_results(competition_id,work_id,average_score,rank_no,award_label)
       VALUES(#{cid},#{wid},#{score},#{rank},#{award})
       """, "cid", cid, "wid", row.get("work_id"), "score", row.get("average_score"),
       "rank", row.get("rank_no"), "award", row.get("award_label"));
   if (!"".equals(row.get("award_label"))) {
    db.exec("""
        INSERT INTO award_certificates(result_id,recipient_names)
        SELECT r.id,COALESCE((SELECT GROUP_CONCAT(m.display_name ORDER BY tm.joined_at,m.id SEPARATOR '、')
          FROM team_members tm JOIN users m ON m.id=tm.user_id WHERE tm.team_id=e.team_id),u.display_name)
        FROM competition_results r JOIN works w ON w.id=r.work_id JOIN entries e ON e.id=w.entry_id
        JOIN users u ON u.id=e.user_id WHERE r.id=#{id}
        """, "id", resultId);
   }
  }
  db.exec("UPDATE competitions SET status='PUBLISHED' WHERE id=#{id}","id",cid);
 }

 private List<Map<String, Object>> readyResults(long cid) {
  identity.role("ADMIN");
  var competition = competitions.lock(cid);
  require("JUDGING".equals(competition.get("status")), 409, "仅评审中的赛事可核定结果");
  var rows = ranked(cid);
  require(!rows.isEmpty(), 409, "没有可发布的作品");
  for (var row : rows) {
   require(Database.id(row, "assigned_count") == 2 && Database.id(row, "reviewed_count") == 2,
       409, "每份作品均需完成两位评委的评分");
  }
  return rows;
 }
 public List<Map<String,Object>> published(long cid){var c=competitions.detail(cid);require("PUBLISHED".equals(c.get("status")),409,"评审结果尚未发布");return db.list("SELECT r.rank_no,r.average_score,w.id work_id,w.title,w.file_id,r.award_label,COALESCE(t.name,u.display_name) display_name FROM competition_results r JOIN works w ON w.id=r.work_id JOIN entries e ON e.id=w.entry_id JOIN users u ON u.id=e.user_id LEFT JOIN teams t ON t.id=e.team_id WHERE r.competition_id=#{id} ORDER BY r.rank_no,w.id","id",cid);}
}
