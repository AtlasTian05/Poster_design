package com.govy.base.service.impl;

import com.govy.base.mapper.Database;
import com.govy.base.service.Identity;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.govy.common.BusinessException.require;

/** Public exhibitions only expose frozen, published results. User state is always scoped to identity. */
@Service
public class DiscoveryService {
 private final Database db;
 private final Identity identity;
 private final CompetitionServiceImpl competitions;
 public DiscoveryService(Database db,Identity identity,CompetitionServiceImpl competitions){this.db=db;this.identity=identity;this.competitions=competitions;}
 private static final String GALLERY_FROM=" FROM competition_results r JOIN competitions c ON c.id=r.competition_id JOIN works w ON w.id=r.work_id JOIN entries e ON e.id=w.entry_id JOIN users u ON u.id=e.user_id LEFT JOIN teams t ON t.id=e.team_id WHERE c.status='PUBLISHED' AND w.audit_status='APPROVED'";
 private static final String GALLERY_FIELDS="SELECT w.id work_id,w.title,w.description,w.file_id,c.id competition_id,c.title competition_title,c.category,r.average_score,r.rank_no,r.award_label,DATE_FORMAT(r.published_at,'%Y-%m-%dT%H:%i:%s') published_at,COALESCE(t.name,u.display_name) display_name,(SELECT COUNT(*) FROM work_likes l WHERE l.work_id=w.id) like_count";
 public Map<String,Object> gallery(String q,String category,boolean awarded,int page){
  String filter=" AND (#{q}='' OR w.title LIKE CONCAT('%',#{q},'%') OR c.title LIKE CONCAT('%',#{q},'%') OR COALESCE(t.name,u.display_name) LIKE CONCAT('%',#{q},'%')) AND (#{category}='' OR c.category=#{category}) AND (#{awarded}=false OR r.award_label<>'')";
  Object[] args={"q",q,"category",category,"awarded",awarded,"offset",(page-1)*12};
  return Map.of("items",db.list(GALLERY_FIELDS+GALLERY_FROM+filter+" ORDER BY r.published_at DESC,c.id DESC,r.rank_no,w.id LIMIT 12 OFFSET #{offset}",args),"total",db.count("SELECT COUNT(*)"+GALLERY_FROM+filter,args),"page",page,"pageSize",12);
 }
 public Map<String,Object> galleryWork(long id){
  var row=db.one(GALLERY_FIELDS+GALLERY_FROM+" AND w.id=#{id}","id",id);
  require(row!=null,404,"作品尚未公开或不存在");
  var uid=identity.optionalId();
  row.put("liked",uid!=null&&db.count("SELECT COUNT(*) FROM work_likes WHERE work_id=#{id} AND user_id=#{uid}","id",id,"uid",uid)>0);
  return row;
 }
 @Transactional public Map<String,Object> like(long id,boolean liked){
  long uid=identity.id();
  require(db.count("SELECT COUNT(*)"+GALLERY_FROM+" AND w.id=#{id}","id",id)==1,404,"作品尚未公开或不存在");
  if(liked)db.exec("INSERT INTO work_likes(work_id,user_id) VALUES(#{id},#{uid}) ON DUPLICATE KEY UPDATE user_id=#{uid}","id",id,"uid",uid);
  else db.exec("DELETE FROM work_likes WHERE work_id=#{id} AND user_id=#{uid}","id",id,"uid",uid);
  long count=db.count("SELECT COUNT(*) FROM work_likes WHERE work_id=#{id}","id",id);
  return Map.of("liked",liked,"like_count",count);
 }
 public Map<String,Object> favorites(int page){
  long uid=identity.id();String from=" FROM competition_favorites f JOIN competitions c ON c.id=f.competition_id WHERE f.user_id=#{uid} AND c.status<>'DRAFT'";
  return Map.of("items",db.list("SELECT c.id,c.title,c.category,c.status,c.cover_id,DATE_FORMAT(c.deadline,'%Y-%m-%dT%H:%i:%s') deadline"+from+" ORDER BY f.created_at DESC,c.id DESC LIMIT 24 OFFSET #{offset}","uid",uid,"offset",(page-1)*24),"total",db.count("SELECT COUNT(*)"+from,"uid",uid),"page",page,"pageSize",24);
 }
 public boolean saved(long cid){identity.id();competitions.detail(cid);return db.count("SELECT COUNT(*) FROM competition_favorites WHERE user_id=#{u} AND competition_id=#{c}","u",identity.id(),"c",cid)>0;}
 @Transactional public void favorite(long cid,boolean save){
  long uid=identity.id();
  if(save){var c=competitions.lock(cid);require(!"DRAFT".equals(c.get("status")),404,"赛事不存在");db.exec("INSERT INTO competition_favorites(user_id,competition_id) VALUES(#{u},#{c}) ON DUPLICATE KEY UPDATE user_id=VALUES(user_id)","u",uid,"c",cid);}
  else db.exec("DELETE FROM competition_favorites WHERE user_id=#{u} AND competition_id=#{c}","u",uid,"c",cid);
 }
 // Watching a contest means having favorited it or being an individual/team entrant.
 private static final String WATCHED="(EXISTS(SELECT 1 FROM competition_favorites f WHERE f.competition_id=c.id AND f.user_id=#{uid}) OR EXISTS(SELECT 1 FROM entries e LEFT JOIN team_members tm ON tm.team_id=e.team_id WHERE e.competition_id=c.id AND (e.user_id=#{uid} OR tm.user_id=#{uid})))";
 private Map<String,Object> notice(String key,String kind,Object cid,String title,String content,Object time){
  Map<String,Object> n=new LinkedHashMap<>();n.put("key",key);n.put("kind",kind);n.put("competition_id",cid);n.put("title",title);n.put("content",content);n.put("time",String.valueOf(time));return n;
 }
 private String stamp(Object value){return String.valueOf(value).replaceAll("[^0-9]","");}
 public Map<String,Object> notifications(){
  long uid=identity.id();List<Map<String,Object>> rows=new ArrayList<>();
  for(var a:db.list("SELECT a.*,c.title competition_title FROM announcements a JOIN competitions c ON c.id=a.competition_id WHERE a.published=1 AND c.status<>'DRAFT' AND "+WATCHED+" ORDER BY a.updated_at DESC,a.id DESC LIMIT 100","uid",uid))
   rows.add(notice("announcement:"+a.get("id")+":"+stamp(a.get("updated_at")),"ANNOUNCEMENT",a.get("competition_id"),String.valueOf(a.get("title")),String.valueOf(a.get("content")),a.get("updated_at")));
  for(var w:db.list("SELECT w.id,w.title,w.audit_status,w.audit_comment,COALESCE(w.audited_at,w.updated_at) audited_at,e.competition_id FROM works w JOIN entries e ON e.id=w.entry_id WHERE w.audit_status<>'PENDING' AND (e.user_id=#{uid} OR EXISTS(SELECT 1 FROM team_members tm WHERE tm.team_id=e.team_id AND tm.user_id=#{uid})) ORDER BY w.audited_at DESC,w.id DESC LIMIT 100","uid",uid))
   rows.add(notice("audit:"+w.get("id")+":"+w.get("audit_status")+":"+stamp(w.get("audited_at")),"AUDIT",w.get("competition_id"),"作品审核："+w.get("title"),("APPROVED".equals(w.get("audit_status"))?"审核通过。":"审核未通过。")+w.get("audit_comment"),w.get("audited_at")));
  for(var a:db.list("SELECT r.*,c.title,w.title work_title FROM competition_results r JOIN competitions c ON c.id=r.competition_id JOIN works w ON w.id=r.work_id JOIN entries e ON e.id=w.entry_id WHERE c.status='PUBLISHED' AND (e.user_id=#{uid} OR EXISTS(SELECT 1 FROM team_members tm WHERE tm.team_id=e.team_id AND tm.user_id=#{uid})) ORDER BY r.published_at DESC,r.id DESC LIMIT 100","uid",uid))
   rows.add(notice("result:"+a.get("work_id"),"RESULT",a.get("competition_id"),"成绩已公布："+a.get("work_title"),"第 "+a.get("rank_no")+" 名 · 平均分 "+a.get("average_score")+("".equals(a.get("award_label"))?"":" · "+a.get("award_label")),a.get("published_at")));
  for(var c:db.list("SELECT c.id,c.title,c.deadline FROM competitions c WHERE c.status='OPEN' AND c.deadline>NOW() AND c.deadline<=DATE_ADD(NOW(),INTERVAL 7 DAY) AND "+WATCHED+" ORDER BY c.deadline LIMIT 100","uid",uid))
   rows.add(notice("deadline:"+c.get("id")+":"+stamp(c.get("deadline")),"DEADLINE",c.get("id"),"即将截止："+c.get("title"),"投稿截止时间："+c.get("deadline")+"。请及时完成投稿；收藏不等于报名。",c.get("deadline")));
  Set<String> read=new HashSet<>();for(var n:db.list("SELECT notification_key FROM notification_reads WHERE user_id=#{uid}","uid",uid))read.add(String.valueOf(n.get("notification_key")));
  rows.sort(Comparator.comparing((Map<String,Object> n)->String.valueOf(n.get("time"))).reversed().thenComparing(n->String.valueOf(n.get("key"))));
  // Keep the full visible inbox bounded and count only its visible unread messages.
  if(rows.size()>100)rows=new ArrayList<>(rows.subList(0,100));
  for(var n:rows)n.put("read",read.contains(n.get("key")));
  return Map.of("items",rows,"unread",rows.stream().filter(n->Boolean.FALSE.equals(n.get("read"))).count());
 }
 @Transactional public void markRead(List<String> keys){
  long uid=identity.id();Set<String> allowed=new HashSet<>();
  @SuppressWarnings("unchecked") var rows=(List<Map<String,Object>>)notifications().get("items");
  for(var n:rows)allowed.add(String.valueOf(n.get("key")));
  require(allowed.containsAll(keys),400,"仅可标记当前账号可见的消息");
  for(String key:new HashSet<>(keys))db.exec("INSERT INTO notification_reads(user_id,notification_key) VALUES(#{u},#{k}) ON DUPLICATE KEY UPDATE notification_key=VALUES(notification_key)","u",uid,"k",key);
 }
}
