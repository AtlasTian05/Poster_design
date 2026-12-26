package com.govy.base.service.impl;
import com.govy.base.mapper.Database;
import com.govy.base.service.FileStorageService;
import com.govy.base.service.Identity;
import com.govy.model.Requests.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.*;
import static com.govy.common.BusinessException.require;
@Service
public class ManagementService {
 private final Database db;private final Identity identity;private final CompetitionServiceImpl competitions;private final PasswordEncoder passwords;
 private final FileStorageService files;
 public ManagementService(Database db,Identity identity,CompetitionServiceImpl competitions,PasswordEncoder passwords,FileStorageService files){this.db=db;this.identity=identity;this.competitions=competitions;this.passwords=passwords;this.files=files;}
 public List<Map<String,Object>> users(String q,String role,int page){identity.role("ADMIN");return db.list("SELECT id,username,display_name,role,enabled,created_at FROM users WHERE (#{q}='' OR username LIKE CONCAT('%',#{q},'%') OR display_name LIKE CONCAT('%',#{q},'%')) AND (#{role}='' OR role=#{role}) ORDER BY id DESC LIMIT 25 OFFSET #{offset}","q",q,"role",role,"offset",(page-1)*25);}
 public long createUser(ManagedUser r){identity.role("ADMIN");require(r.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72,400,"密码不能超过72个UTF-8字节");return db.insert("INSERT INTO users(username,password_hash,display_name,role) VALUES(#{user},#{password},#{name},#{role})","user",r.username().toLowerCase(Locale.ROOT),"password",passwords.encode(r.password()),"name",r.displayName(),"role",r.role());}
 @Transactional public void enabled(long uid,boolean enabled){identity.role("ADMIN");var u=db.one("SELECT * FROM users WHERE id=#{id} FOR UPDATE","id",uid);require(u!=null,404,"用户不存在");require(!"ADMIN".equals(u.get("role")),409,"不能停用管理员账号");if(!enabled&&"JUDGE".equals(u.get("role")))require(db.count("SELECT COUNT(*) FROM judge_assignments a JOIN works w ON w.id=a.work_id JOIN entries e ON e.id=w.entry_id JOIN competitions c ON c.id=e.competition_id WHERE a.judge_id=#{id} AND c.status='JUDGING'","id",uid)==0,409,"该评委仍有进行中的任务，请先调整分配");db.exec("UPDATE users SET enabled=#{enabled} WHERE id=#{id}","enabled",enabled?1:0,"id",uid);}
 public List<Map<String,Object>> teams(long cid){identity.role("ADMIN");competitions.detail(cid);var list=db.list("SELECT t.id,t.name,t.captain_id,u.display_name captain_name,t.created_at,COALESCE(d.advisor,'') advisor,(SELECT COUNT(*) FROM entries e WHERE e.team_id=t.id) submitted FROM teams t JOIN users u ON u.id=t.captain_id LEFT JOIN team_details d ON d.team_id=t.id WHERE t.competition_id=#{id} ORDER BY t.id DESC","id",cid);for(var t:list)t.put("members",db.list("SELECT u.id,u.display_name,u.enabled FROM team_members m JOIN users u ON u.id=m.user_id WHERE m.team_id=#{id} ORDER BY m.joined_at,u.id","id",t.get("id")));return list;}
 public Map<String,Object> teamDirectory(String q,Long competitionId,int page){
  identity.role("ADMIN");
  int pageSize=20;
  String scope="""
      FROM teams t JOIN users u ON u.id=t.captain_id JOIN competitions c ON c.id=t.competition_id
      LEFT JOIN team_details d ON d.team_id=t.id
      WHERE (#{competitionId} IS NULL OR c.id=#{competitionId})
        AND (#{q}='' OR INSTR(t.name,#{q})>0 OR INSTR(u.display_name,#{q})>0)
      """;
  var items=db.list("""
      SELECT t.id,t.name,c.id competition_id,c.title competition_title,u.display_name captain_name,COALESCE(d.advisor,'') advisor,
             (SELECT COUNT(*) FROM team_members m WHERE m.team_id=t.id) member_count,
             EXISTS(SELECT 1 FROM entries e JOIN works w ON w.entry_id=e.id WHERE e.team_id=t.id) submitted
      """+scope+" ORDER BY t.id DESC LIMIT 20 OFFSET #{offset}",
      "q",q.trim(),"competitionId",competitionId,"offset",(page-1)*pageSize);
  return Map.of("items",items,"total",db.count("SELECT COUNT(*) "+scope,"q",q.trim(),"competitionId",competitionId),"pageSize",pageSize);
 }
 @Transactional public void audit(long cid,long wid,Audit r){identity.role("ADMIN");var c=competitions.lock(cid);require(Set.of("OPEN","JUDGING").contains(c.get("status")),409,"该赛事当前不能审核");require(db.count("SELECT COUNT(*) FROM works w JOIN entries e ON e.id=w.entry_id WHERE w.id=#{wid} AND e.competition_id=#{cid}","wid",wid,"cid",cid)==1,404,"作品不存在");require(db.count("SELECT COUNT(*) FROM judge_assignments WHERE work_id=#{id}","id",wid)==0,409,"作品已分配评委，不能更改审核状态");require(!"REJECTED".equals(r.status())||!r.comment().isBlank(),400,"退回作品时请填写原因");db.exec("UPDATE works SET audit_status=#{status},audit_comment=#{comment},audited_by=#{uid},audited_at=CURRENT_TIMESTAMP WHERE id=#{id}","status",r.status(),"comment",r.comment(),"uid",identity.id(),"id",wid);}
 @Transactional public void award(long cid,long wid,String label){identity.role("ADMIN");var c=competitions.lock(cid);require("JUDGING".equals(c.get("status")),409,"只能在发布结果前设置奖项");require(Set.of("","一等奖","二等奖","三等奖","优秀奖").contains(label),400,"奖项无效");require(db.exec("UPDATE works w JOIN entries e ON e.id=w.entry_id SET w.award_label=#{label} WHERE w.id=#{id} AND e.competition_id=#{cid} AND w.audit_status='APPROVED'","label",label,"id",wid,"cid",cid)==1,404,"可参评作品不存在");}
 @Transactional public void featured(long cid,boolean value){identity.role("ADMIN");var c=competitions.lock(cid);require(!"DRAFT".equals(c.get("status")),409,"草稿赛事不能设为精选");db.exec("UPDATE competitions SET featured=#{v} WHERE id=#{id}","v",value?1:0,"id",cid);}
 @Transactional
 public void deleteDraft(long cid) {
  identity.role("ADMIN");
  var competition = competitions.lock(cid);
  require("DRAFT".equals(competition.get("status")), 409, "仅可删除赛事草稿");
  require(db.count("SELECT COUNT(*) FROM announcements WHERE competition_id=#{id}", "id", cid) == 0,
      409, "请先处理赛事关联公告");
  db.exec("DELETE FROM competitions WHERE id=#{id}", "id", cid);
 }
 public List<Map<String,Object>> announcements(Long cid,boolean admin){if(admin)identity.role("ADMIN");else competitions.detail(cid);return db.list("SELECT a.id,a.competition_id,c.title competition_title,a.title,a.content,a.published,a.cover_id,a.updated_at FROM announcements a JOIN competitions c ON c.id=a.competition_id WHERE (#{cid} IS NULL OR a.competition_id=#{cid}) AND (#{admin}=1 OR (a.published=1 AND c.status<>'DRAFT')) ORDER BY a.updated_at DESC,a.id DESC LIMIT 100","cid",cid,"admin",admin?1:0);}
 @Transactional public long announcement(Long id,Announcement r){
  identity.role("ADMIN");
  competitions.lock(r.competitionId());
  Long cover = r.coverId();
  int published = r.published() ? 1 : 0;
  if (id == null) {
   if (cover != null) files.own(cover,identity.id(),"COVER");
   return db.insert("""
       INSERT INTO announcements(competition_id,title,content,published,author_id,cover_id)
       VALUES(#{cid},#{title},#{content},#{published},#{uid},#{cover})
       ""","cid",r.competitionId(),"title",r.title(),"content",r.content(),"published",published,"uid",identity.id(),"cover",cover);
  }
  var current = db.one("SELECT id,cover_id FROM announcements WHERE id=#{id} AND competition_id=#{cid} FOR UPDATE","id",id,"cid",r.competitionId());
  require(current!=null,404,"公告不存在或所属赛事不匹配");
  Long currentCover = current.get("cover_id") instanceof Number number ? number.longValue() : null;
  if (cover != null && !cover.equals(currentCover)) files.own(cover,identity.id(),"COVER");
  if (cover == null && !Boolean.TRUE.equals(r.clearCover())) cover = currentCover;
  db.exec("UPDATE announcements SET title=#{title},content=#{content},published=#{published},cover_id=#{cover} WHERE id=#{id}",
      "title",r.title(),"content",r.content(),"published",published,"cover",cover,"id",id);
  return id;
 }
 @Transactional public void deleteAnnouncement(long id){identity.role("ADMIN");var a=db.one("SELECT competition_id FROM announcements WHERE id=#{id}","id",id);require(a!=null,404,"公告不存在");competitions.lock(Database.id(a,"competition_id"));require(db.exec("DELETE FROM announcements WHERE id=#{id} AND published=0","id",id)==1,409,"请先撤回公告再删除");}
}
