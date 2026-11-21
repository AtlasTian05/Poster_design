package com.govy.base.service.impl;
import com.govy.base.mapper.Database;import com.govy.base.service.*;import com.govy.model.Requests.Work;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.util.*;import static com.govy.common.BusinessException.require;
/** Atomic personal or team submission; only the captain can edit a team work. */
@Service public class WorkServiceImpl {
 private final Database db;private final Identity identity;private final CompetitionServiceImpl competitions;private final FileStorageService files;private final TeamService teams;
 public WorkServiceImpl(Database db,Identity identity,CompetitionServiceImpl competitions,FileStorageService files,TeamService teams){this.db=db;this.identity=identity;this.competitions=competitions;this.files=files;this.teams=teams;}
 @Transactional public long saveWorkAndEnlist(long cid,Work r){
  identity.role("PARTICIPANT");var c=competitions.lock(cid);competitions.openForSubmission(c);long user=identity.id();
  var team=teams.membership(cid,user);Long teamId=null;
  if(team!=null){require(Database.id(team,"captain_id")==user,403,"团队作品由队长统一投稿");teamId=Database.id(team,"id");require(db.count("SELECT COUNT(*) FROM team_members WHERE team_id=#{id}","id",teamId)>=2,409,"团队至少需要两名成员才能投稿");}
  files.own(r.fileId(),user,"WORK");long entry=db.insert("INSERT INTO entries(competition_id,user_id,team_id) VALUES(#{cid},#{uid},#{team})","cid",cid,"uid",user,"team",teamId);
  return db.insert("INSERT INTO works(entry_id,title,description,file_id) VALUES(#{entry},#{title},#{description},#{file})","entry",entry,"title",r.title(),"description",r.description(),"file",r.fileId());
 }
 @Transactional public void update(long entry,Work r){identity.role("PARTICIPANT");var e=db.one("SELECT * FROM entries WHERE id=#{id}","id",entry);require(e!=null,404,"参赛记录不存在");require(Database.id(e,"user_id")==identity.id(),403,"仅投稿者或团队队长可以修改作品");competitions.openForSubmission(competitions.lock(Database.id(e,"competition_id")));files.own(r.fileId(),identity.id(),"WORK");db.exec("UPDATE works SET title=#{title},description=#{description},file_id=#{file},audit_status='PENDING',audit_comment='',audited_by=NULL,audited_at=NULL WHERE entry_id=#{entry}","title",r.title(),"description",r.description(),"file",r.fileId(),"entry",entry);}
 public List<Map<String,Object>> mine(){identity.role("PARTICIPANT");return db.list("SELECT e.id entry_id,e.competition_id,e.team_id,t.name team_name,(e.user_id=#{uid}) can_edit,c.title competition_title,c.status,DATE_FORMAT(c.deadline,'%Y-%m-%dT%H:%i:%s') deadline,w.id work_id,w.title,w.description,w.file_id,w.audit_status,w.audit_comment,r.rank_no,r.average_score,r.award_label FROM entries e JOIN competitions c ON c.id=e.competition_id JOIN works w ON w.entry_id=e.id LEFT JOIN teams t ON t.id=e.team_id LEFT JOIN competition_results r ON r.work_id=w.id WHERE e.user_id=#{uid} OR EXISTS(SELECT 1 FROM team_members m WHERE m.team_id=e.team_id AND m.user_id=#{uid}) ORDER BY e.id DESC","uid",identity.id());}
}
