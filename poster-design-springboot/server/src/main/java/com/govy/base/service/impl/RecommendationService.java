package com.govy.base.service.impl;
import com.govy.base.mapper.Database;
import com.govy.base.service.Identity;
import org.springframework.stereotype.Service;
import java.util.*;
@Service
public class RecommendationService {
 private final Database db;private final Identity identity;
 public RecommendationService(Database db,Identity identity){this.db=db;this.identity=identity;}
 public List<Map<String,Object>> recommend(){
  Long uid=identity.optionalId();
  var rows=db.list("SELECT c.id,c.title,c.category,c.cover_id,c.status,c.featured,DATE_FORMAT(c.deadline,'%Y-%m-%dT%H:%i:%s') deadline,EXISTS(SELECT 1 FROM entries h JOIN competitions old ON old.id=h.competition_id WHERE old.category=c.category AND (h.user_id=#{uid} OR EXISTS(SELECT 1 FROM team_members hm WHERE hm.team_id=h.team_id AND hm.user_id=#{uid}))) preferred FROM competitions c WHERE (c.status='PUBLISHED' OR (c.status='OPEN' AND c.deadline>CURRENT_TIMESTAMP)) AND NOT EXISTS(SELECT 1 FROM entries e WHERE e.competition_id=c.id AND (e.user_id=#{uid} OR EXISTS(SELECT 1 FROM team_members m WHERE m.team_id=e.team_id AND m.user_id=#{uid}))) ORDER BY c.featured DESC,preferred DESC,(c.status='OPEN') DESC,CASE WHEN c.status='OPEN' THEN c.deadline ELSE NULL END ASC,c.id DESC LIMIT 3","uid",uid);
  for(var r:rows){boolean featured=((Number)r.get("featured")).intValue()==1;boolean preferred=((Number)r.get("preferred")).intValue()==1;r.put("recommendation_reason",featured?"编辑精选":preferred?"与你的参赛类别相近":"OPEN".equals(r.get("status"))?"正在征集，值得关注":"发现优秀参赛作品");}
  return rows;
 }
}
