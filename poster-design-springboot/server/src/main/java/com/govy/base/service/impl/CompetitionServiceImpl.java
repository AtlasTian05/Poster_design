package com.govy.base.service.impl;
import com.govy.base.mapper.Database;import com.govy.base.service.*;import com.govy.model.Requests.*;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.time.*;import java.util.*;import static com.govy.common.BusinessException.require;
@Service public class CompetitionServiceImpl {
 private final Database db;private final Identity identity;private final FileStorageService files;
 public CompetitionServiceImpl(Database db,Identity identity,FileStorageService files){this.db=db;this.identity=identity;this.files=files;}
 public List<Map<String,Object>> list(String q,String category,String status,int page){return db.list("SELECT c.id,c.title,c.category,c.description,c.cover_id,c.status,DATE_FORMAT(c.deadline,'%Y-%m-%dT%H:%i:%s') deadline,(SELECT COUNT(*) FROM entries e WHERE e.competition_id=c.id) entry_count FROM competitions c WHERE c.status<>'DRAFT' AND (#{q}='' OR c.title LIKE CONCAT('%',#{q},'%')) AND (#{category}='' OR c.category=#{category}) AND (#{status}='' OR c.status=#{status}) ORDER BY c.id DESC LIMIT 24 OFFSET #{offset}","q",q,"category",category,"status",status,"offset",(page-1)*24);}
 public List<Map<String,Object>> admin(){
  identity.role("ADMIN");
  return db.list("""
      SELECT c.*, DATE_FORMAT(c.deadline,'%Y-%m-%dT%H:%i:%s') deadline,
             (SELECT COUNT(*) FROM entries e WHERE e.competition_id=c.id) entry_count,
             (SELECT COUNT(*) FROM teams t WHERE t.competition_id=c.id) team_count,
             (SELECT COUNT(*) FROM entries e JOIN works w ON w.entry_id=e.id
              WHERE e.competition_id=c.id AND w.audit_status='PENDING') pending_count
      FROM competitions c ORDER BY c.id DESC
      """);
 }
 public Map<String,Object> detail(long id){var c=db.one("SELECT c.*,DATE_FORMAT(c.deadline,'%Y-%m-%dT%H:%i:%s') deadline,(SELECT COUNT(*) FROM entries e WHERE e.competition_id=c.id) entry_count FROM competitions c WHERE c.id=#{id}","id",id);require(c!=null&&(!"DRAFT".equals(c.get("status"))||"ADMIN".equals(identity.role())),404,"赛事不存在");return c;}
 public Map<String,Object> lock(long id){var c=db.one("SELECT * FROM competitions WHERE id=#{id} FOR UPDATE","id",id);require(c!=null,404,"赛事不存在");return c;}
 private LocalDateTime deadline(Map<String,Object> c){Object value=c.get("deadline");return value instanceof LocalDateTime d?d:((java.sql.Timestamp)value).toLocalDateTime();}
 public void openForSubmission(Map<String,Object> c){require("OPEN".equals(c.get("status")),409,"当前赛事未开放投稿");require(deadline(c).isAfter(LocalDateTime.now()),409,"投稿已截止");}
 @Transactional public long save(Long id,Competition r){identity.role("ADMIN");require(r.deadline().isAfter(LocalDateTime.now()),400,"截止时间应晚于当前时间");files.own(r.coverId(),identity.id(),"COVER");
  if(id==null)return db.insert("INSERT INTO competitions(title,category,description,deadline,cover_id,status) VALUES(#{title},#{category},#{description},#{deadline},#{cover},'DRAFT')","title",r.title(),"category",r.category(),"description",r.description(),"deadline",r.deadline(),"cover",r.coverId());
  var c=lock(id);require("DRAFT".equals(c.get("status")),409,"仅草稿赛事可编辑");db.exec("UPDATE competitions SET title=#{title},category=#{category},description=#{description},deadline=#{deadline},cover_id=#{cover} WHERE id=#{id}","title",r.title(),"category",r.category(),"description",r.description(),"deadline",r.deadline(),"cover",r.coverId(),"id",id);return id;
 }
 @Transactional public void phase(long id,String target){identity.role("ADMIN");var c=lock(id);
  if(target.equals("OPEN")){require("DRAFT".equals(c.get("status")),409,"仅草稿可开放");require(deadline(c).isAfter(LocalDateTime.now()),409,"截止时间已过");}
  else{require("OPEN".equals(c.get("status")),409,"仅投稿中的赛事可进入评审");require(!deadline(c).isAfter(LocalDateTime.now()),409,"投稿截止后才能评审");}
  if(target.equals("JUDGING"))require(db.count("SELECT COUNT(*) FROM works w JOIN entries e ON e.id=w.entry_id WHERE e.competition_id=#{id} AND w.audit_status='PENDING'","id",id)==0,409,"请先完成所有作品审核");
  db.exec("UPDATE competitions SET status=#{status} WHERE id=#{id}","status",target,"id",id);
 }
 public List<Map<String,Object>> works(long id){identity.role("ADMIN");detail(id);var rows=db.list("SELECT w.*,e.user_id,e.team_id,t.name team_name,COALESCE(t.name,u.display_name) display_name,(SELECT COUNT(*) FROM judge_assignments a WHERE a.work_id=w.id) assigned_count,(SELECT COUNT(*) FROM reviews rr JOIN judge_assignments a ON a.id=rr.assignment_id WHERE a.work_id=w.id) reviewed_count FROM works w JOIN entries e ON w.entry_id=e.id JOIN users u ON u.id=e.user_id LEFT JOIN teams t ON t.id=e.team_id WHERE e.competition_id=#{id} ORDER BY w.id","id",id);for(var w:rows)w.put("review_details",db.list("SELECT a.judge_id,u.display_name,r.score,r.comment FROM judge_assignments a JOIN users u ON u.id=a.judge_id LEFT JOIN reviews r ON r.assignment_id=a.id WHERE a.work_id=#{id} ORDER BY a.id","id",w.get("id")));return rows;}
 public List<Map<String,Object>> judges(){identity.role("ADMIN");return db.list("SELECT id,display_name FROM users WHERE role='JUDGE' AND enabled=1 ORDER BY id");}
 @Transactional public void assign(long competition,long work,Assign r){identity.role("ADMIN");var c=lock(competition);require("JUDGING".equals(c.get("status")),409,"仅评审阶段可分配评委");require(new HashSet<>(r.judgeIds()).size()==2,400,"请选择两位不同评委");require(db.count("SELECT COUNT(*) FROM works w JOIN entries e ON w.entry_id=e.id WHERE w.id=#{work} AND e.competition_id=#{cid} AND w.audit_status='APPROVED'","work",work,"cid",competition)==1,404,"作品不存在");
  require(db.count("SELECT COUNT(*) FROM reviews r JOIN judge_assignments a ON a.id=r.assignment_id WHERE a.work_id=#{work}","work",work)==0,409,"已有评分的作品不能更换评委");
  for(long judge:r.judgeIds().stream().sorted().toList()){
   var user=db.one("SELECT role,enabled FROM users WHERE id=#{id} FOR UPDATE","id",judge);
   require(user!=null&&"JUDGE".equals(user.get("role"))&&((Number)user.get("enabled")).intValue()==1,400,"评委不可用");
   require(db.count("SELECT COUNT(*) FROM entries e JOIN works w ON w.entry_id=e.id WHERE w.id=#{work} AND (e.user_id=#{judge} OR EXISTS(SELECT 1 FROM team_members m WHERE m.team_id=e.team_id AND m.user_id=#{judge}))","work",work,"judge",judge)==0,400,"评委需要回避");
  }
  db.exec("DELETE FROM judge_assignments WHERE work_id=#{work}","work",work);for(long judge:r.judgeIds())db.insert("INSERT INTO judge_assignments(work_id,judge_id) VALUES(#{work},#{judge})","work",work,"judge",judge);
 }
}
