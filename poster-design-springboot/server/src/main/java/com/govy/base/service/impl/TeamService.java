package com.govy.base.service.impl;

import com.govy.base.mapper.Database;
import com.govy.base.service.Identity;
import com.govy.model.Requests.TeamName;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.util.*;
import static com.govy.common.BusinessException.require;

/** A team belongs to one competition. All mutations use its competition row lock. */
@Service
public class TeamService {
 private final Database db;
 private final Identity identity;
 private final CompetitionServiceImpl competitions;
 private static final SecureRandom RANDOM=new SecureRandom();
 public TeamService(Database db,Identity identity,CompetitionServiceImpl competitions){this.db=db;this.identity=identity;this.competitions=competitions;}
 private String code(){byte[] value=new byte[8];RANDOM.nextBytes(value);return HexFormat.of().formatHex(value).toUpperCase(Locale.ROOT);}
 public Map<String,Object> membership(long cid,long uid){return db.one("SELECT t.*,COALESCE(d.advisor,'') advisor FROM teams t JOIN team_members m ON m.team_id=t.id LEFT JOIN team_details d ON d.team_id=t.id WHERE t.competition_id=#{cid} AND m.user_id=#{uid}","cid",cid,"uid",uid);}
 public Map<String,Object> current(long cid){
  identity.role("PARTICIPANT");competitions.detail(cid);var t=membership(cid,identity.id());if(t==null)return Map.of();
  long id=Database.id(t,"id");t.put("members",db.list("SELECT u.id,u.display_name FROM team_members m JOIN users u ON u.id=m.user_id WHERE m.team_id=#{id} ORDER BY m.joined_at,u.id","id",id));
  t.put("is_captain",Database.id(t,"captain_id")==identity.id());t.put("submitted",db.count("SELECT COUNT(*) FROM entries WHERE team_id=#{id}","id",id)>0);return t;
 }
 public List<Map<String,Object>> mine(){identity.role("PARTICIPANT");return db.list("SELECT t.id,t.name,t.competition_id,t.captain_id,c.title competition_title,c.status,(SELECT COUNT(*) FROM team_members x WHERE x.team_id=t.id) member_count,(SELECT COUNT(*) FROM entries e WHERE e.team_id=t.id) submitted FROM teams t JOIN team_members m ON m.team_id=t.id JOIN competitions c ON c.id=t.competition_id WHERE m.user_id=#{uid} ORDER BY t.id DESC","uid",identity.id());}
 private void available(long cid,long uid){require(db.count("SELECT COUNT(*) FROM entries WHERE competition_id=#{cid} AND user_id=#{uid}","cid",cid,"uid",uid)==0,409,"已个人投稿，不能再加入队伍");require(membership(cid,uid)==null,409,"你已加入本赛事的队伍");}
 private Map<String,Object> activeTeam(long cid,boolean captain){
  identity.role("PARTICIPANT");competitions.openForSubmission(competitions.lock(cid));var t=membership(cid,identity.id());require(t!=null,404,"你尚未加入队伍");
  if(captain)require(Database.id(t,"captain_id")==identity.id(),403,"仅队长可以管理队伍");
  return t;
 }
 private Map<String,Object> mutable(long cid,boolean captain){
  var t=activeTeam(cid,captain);
  require(db.count("SELECT COUNT(*) FROM entries WHERE team_id=#{id}","id",t.get("id"))==0,409,"已投稿，团队名单已锁定");return t;
 }
 @Transactional public Map<String,Object> create(long cid,TeamName r){
  identity.role("PARTICIPANT");competitions.openForSubmission(competitions.lock(cid));available(cid,identity.id());
  long id=db.insert("INSERT INTO teams(competition_id,captain_id,name,invite_code) VALUES(#{cid},#{uid},#{name},#{code})","cid",cid,"uid",identity.id(),"name",r.name().trim(),"code",code());
  db.exec("INSERT INTO team_members(team_id,competition_id,user_id) VALUES(#{id},#{cid},#{uid})","id",id,"cid",cid,"uid",identity.id());
  return current(cid);
 }
 @Transactional public Map<String,Object> join(long cid,String invitation){
  identity.role("PARTICIPANT");competitions.openForSubmission(competitions.lock(cid));available(cid,identity.id());
  var t=db.one("SELECT * FROM teams WHERE competition_id=#{cid} AND invite_code=#{code}","cid",cid,"code",invitation.trim().toUpperCase(Locale.ROOT));require(t!=null,404,"邀请码无效或不属于此赛事");
  long teamId=Database.id(t,"id");
  addMember(cid,teamId,identity.id());
  db.exec("UPDATE team_invitations SET status='ACCEPTED' WHERE team_id=#{id} AND recipient_id=#{uid} AND status='PENDING'",
      "id",teamId,"uid",identity.id());
  return current(cid);
 }

 @Transactional
 public void advisor(long cid, String advisor) {
  var team = activeTeam(cid, true);
  var names = Arrays.stream(advisor.split("[、，,\\r\\n]+"))
      .map(String::strip).filter(name -> !name.isEmpty()).distinct().toList();
  require(names.stream().allMatch(name -> name.length() <= 80),400,"每位指导教师的姓名不能超过 80 字");
  db.exec("""
      INSERT INTO team_details(team_id,advisor) VALUES(#{id},#{name})
      ON DUPLICATE KEY UPDATE advisor=#{name}
      """, "id", team.get("id"), "name", String.join("、", names));
 }

 @Transactional
 public void invite(long cid, String username) {
  var team = mutable(cid, true);
  long teamId = Database.id(team, "id");
  var user = db.one("SELECT id FROM users WHERE username=#{name} AND role='PARTICIPANT' AND enabled=1",
      "name", username.toLowerCase(Locale.ROOT));
  require(user != null, 404, "未找到可邀请的参赛账号");
  long recipient = Database.id(user, "id");
  available(cid, recipient);
  require(db.count("SELECT COUNT(*) FROM team_members WHERE team_id=#{id}", "id", teamId) < 4, 409, "队伍已满");
  var previous = db.one("SELECT id,status FROM team_invitations WHERE team_id=#{id} AND recipient_id=#{uid}",
      "id", teamId, "uid", recipient);
  require(previous == null || !"PENDING".equals(previous.get("status")), 409, "这位参赛者已有待处理邀请");
  require(db.count("SELECT COUNT(*) FROM team_invitations WHERE team_id=#{id} AND status='PENDING'", "id", teamId) < 20,
      409, "请先处理已有邀请");
  db.exec("""
      INSERT INTO team_invitations(team_id,sender_id,recipient_id) VALUES(#{id},#{sender},#{uid})
      ON DUPLICATE KEY UPDATE status='PENDING',created_at=CURRENT_TIMESTAMP,updated_at=CURRENT_TIMESTAMP
      """, "id", teamId, "sender", identity.id(), "uid", recipient);
 }

 public List<Map<String, Object>> invitations(boolean sent, int page) {
  identity.role("PARTICIPANT");
  String mailbox = sent ? "i.sender_id" : "i.recipient_id";
  return db.list("""
      SELECT i.id,i.status,i.created_at,i.updated_at,t.name team_name,c.id competition_id,c.title competition_title,
             sender.display_name sender_name,receiver.display_name recipient_name,
             (c.status='OPEN' AND c.deadline>NOW() AND receiver.enabled=1
              AND NOT EXISTS(SELECT 1 FROM entries e WHERE e.team_id=t.id)
              AND NOT EXISTS(SELECT 1 FROM entries e WHERE e.competition_id=c.id AND e.user_id=i.recipient_id)
              AND NOT EXISTS(SELECT 1 FROM team_members m WHERE m.competition_id=c.id AND m.user_id=i.recipient_id)
              AND (SELECT COUNT(*) FROM team_members m WHERE m.team_id=t.id)<4) can_accept
      FROM team_invitations i JOIN teams t ON t.id=i.team_id JOIN competitions c ON c.id=t.competition_id
      JOIN users sender ON sender.id=i.sender_id JOIN users receiver ON receiver.id=i.recipient_id
      WHERE
      """ + mailbox + """
      =#{uid} ORDER BY i.updated_at DESC,i.id DESC LIMIT 20 OFFSET #{offset}
      """, "uid", identity.id(), "offset", (page - 1) * 20);
 }

 @Transactional
 public void respond(long cid, long inviteId, String action) {
  identity.role("PARTICIPANT");
  var competition = competitions.lock(cid);
  var invite = db.one("""
      SELECT i.* FROM team_invitations i JOIN teams t ON t.id=i.team_id
      WHERE i.id=#{id} AND t.competition_id=#{cid} FOR UPDATE
      """, "id", inviteId, "cid", cid);
  String actor = "WITHDRAWN".equals(action) ? "sender_id" : "recipient_id";
  require(invite != null && Database.id(invite, actor) == identity.id(), 404, "邀请不存在");
  require("PENDING".equals(invite.get("status")), 409, "邀请已处理");
  if ("ACCEPTED".equals(action)) {
   competitions.openForSubmission(competition);
   available(cid, identity.id());
   addMember(cid, Database.id(invite, "team_id"), identity.id());
  }
  db.exec("UPDATE team_invitations SET status=#{status} WHERE id=#{id}", "status", action, "id", inviteId);
 }

 private void addMember(long cid, long teamId, long uid) {
  require(db.count("SELECT COUNT(*) FROM entries WHERE team_id=#{id}", "id", teamId) == 0,
      409, "该队伍已投稿，无法加入");
  require(db.count("SELECT COUNT(*) FROM team_members WHERE team_id=#{id}", "id", teamId) < 4,
      409, "队伍已满，最多四人");
  db.exec("INSERT INTO team_members(team_id,competition_id,user_id) VALUES(#{id},#{cid},#{uid})",
      "id", teamId, "cid", cid, "uid", uid);
 }
 @Transactional public void rename(long cid,TeamName r){var t=mutable(cid,true);db.exec("UPDATE teams SET name=#{name} WHERE id=#{id}","name",r.name().trim(),"id",t.get("id"));}
 @Transactional public void renew(long cid){var t=mutable(cid,true);db.exec("UPDATE teams SET invite_code=#{code} WHERE id=#{id}","code",code(),"id",t.get("id"));}
 @Transactional public void remove(long cid,long uid){var t=mutable(cid,true);require(uid!=Database.id(t,"captain_id"),400,"队长不能移除自己，请使用解散队伍");require(db.exec("DELETE FROM team_members WHERE team_id=#{id} AND user_id=#{uid}","id",t.get("id"),"uid",uid)==1,404,"成员不存在");}
 @Transactional public void leave(long cid){var t=mutable(cid,false);require(Database.id(t,"captain_id")!=identity.id(),409,"队长请先解散队伍");db.exec("DELETE FROM team_members WHERE team_id=#{id} AND user_id=#{uid}","id",t.get("id"),"uid",identity.id());}
 @Transactional public void disband(long cid){var t=mutable(cid,true);db.exec("DELETE FROM team_members WHERE team_id=#{id}","id",t.get("id"));db.exec("DELETE FROM teams WHERE id=#{id}","id",t.get("id"));}
}
