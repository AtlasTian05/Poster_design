package com.govy.base.config;
import com.fasterxml.jackson.databind.*;
import com.govy.base.mapper.Database;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.nio.file.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;

/** Explicitly enabled fictional fixtures; never modifies a populated database. */
@Component @ConditionalOnProperty(name="app.seed",havingValue="true")
public class Bootstrap implements ApplicationRunner {
 private final Database db;private final PasswordEncoder passwords;private final ObjectMapper json;private final Path root;private final String password;
 public Bootstrap(Database db,PasswordEncoder passwords,ObjectMapper json,@Value("${app.storage}") String root,@Value("${app.seed-password}") String password){this.db=db;this.passwords=passwords;this.json=json;this.root=Path.of(root);this.password=password;}
 private long file(long owner,String key,String purpose)throws Exception{
  try(var in=new ClassPathResource("seed/"+key).getInputStream()){Files.copy(in,root.resolve(key),StandardCopyOption.REPLACE_EXISTING);}
  return db.insert("INSERT INTO stored_files(owner_id,storage_key,purpose,byte_size) VALUES(#{owner},#{key},#{purpose},#{size})","owner",owner,"key",key,"purpose",purpose,"size",Files.size(root.resolve(key)));
 }
 @Override @Transactional public void run(ApplicationArguments args)throws Exception{
  if(db.count("SELECT COUNT(*) FROM users")>0)return;
  if(password.length()<8)throw new IllegalArgumentException("APP_SEED_PASSWORD must contain 8 characters");
  Files.createDirectories(root);JsonNode catalog;
  try(var in=new ClassPathResource("seed/catalog.json").getInputStream()){catalog=json.readTree(in);}
  Map<String,Long> users=new HashMap<>();String hash=passwords.encode(password);
  for(var u:catalog.get("users"))users.put(u.get("username").asText(),db.insert("INSERT INTO users(username,display_name,role,password_hash) VALUES(#{login},#{name},#{role},#{password})","login",u.get("username").asText(),"name",u.get("displayName").asText(),"role",u.get("role").asText(),"password",hash));
  long admin=users.get("admin");
  for(var c:catalog.get("competitions")){
   String state=c.get("status").asText();long cover=file(admin,c.get("cover").asText(),"COVER");
   long cid=db.insert("INSERT INTO competitions(title,category,description,deadline,cover_id,status,featured) VALUES(#{title},#{category},#{description},#{deadline},#{cover},#{status},#{featured})","title",c.get("title").asText(),"category",c.get("category").asText(),"description",c.get("description").asText(),"deadline",LocalDate.now().plusDays(c.get("deadlineDays").asInt()).atTime(18,0),"cover",cover,"status",state,"featured",c.get("featured").asBoolean());
   int index=0;
   for(var w:c.get("works")){
    long owner=users.get(w.get("owner").asText());Long team=null;
    if(w.has("teamMembers")){
     team=db.insert("INSERT INTO teams(competition_id,captain_id,name,invite_code) VALUES(#{c},#{u},#{name},#{code})","c",cid,"u",owner,"name",w.get("teamName").asText(),"code",UUID.randomUUID().toString().replace("-","").substring(0,16));
     for(var member:w.get("teamMembers"))db.exec("INSERT INTO team_members(team_id,competition_id,user_id) VALUES(#{t},#{c},#{u})","t",team,"c",cid,"u",users.get(member.asText()));
    }
    long f=file(owner,w.get("file").asText(),"WORK"),entry=db.insert("INSERT INTO entries(competition_id,user_id,team_id) VALUES(#{c},#{u},#{t})","c",cid,"u",owner,"t",team);
    String audit=w.get("audit").asText(),award="PUBLISHED".equals(state)?(index==0?"一等奖":index==1?"二等奖":index==2?"三等奖":""):"";
    long wid=db.insert("INSERT INTO works(entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(#{e},#{title},#{description},#{f},#{audit},#{comment},#{admin},#{time},#{award})","e",entry,"title",w.get("title").asText(),"description",w.get("description").asText(),"f",f,"audit",audit,"comment","REJECTED".equals(audit)?"演示反馈：请补充原创素材来源与设计推演。":"PENDING".equals(audit)?"":"演示审核：主题与格式符合要求。","admin","PENDING".equals(audit)?null:admin,"time","PENDING".equals(audit)?null:LocalDateTime.now(),"award",award);
    if("PUBLISHED".equals(state)||"JUDGING".equals(state)){
     int j=0;for(String login:List.of("judge1","judge2")){
      long assignment=db.insert("INSERT INTO judge_assignments(work_id,judge_id) VALUES(#{w},#{j})","w",wid,"j",users.get(login));
      if("PUBLISHED".equals(state)||index==0)db.exec("INSERT INTO reviews(assignment_id,score,comment) VALUES(#{a},#{score},#{comment})","a",assignment,"score",w.get("score").decimalValue().add(new BigDecimal(j++==0?"0.50":"-0.50")),"comment","《"+w.get("title").asText()+"》："+(j==1?"主题表达清楚，图形组织完整。":"阅读层次明确，建议进一步推敲细节。"));
     }
    }
    if("PUBLISHED".equals(state)){
     long result = db.insert("INSERT INTO competition_results(competition_id,work_id,average_score,rank_no,award_label) VALUES(#{c},#{w},#{score},#{rank},#{award})","c",cid,"w",wid,"score",w.get("score").decimalValue(),"rank",index+1,"award",award);
     if(!award.isEmpty())db.exec("""
         INSERT INTO award_certificates(result_id,recipient_names)
         SELECT #{id},COALESCE((SELECT GROUP_CONCAT(u.display_name ORDER BY m.joined_at,u.id SEPARATOR '、')
           FROM team_members m JOIN users u ON u.id=m.user_id WHERE m.team_id=#{team}),owner.display_name)
         FROM users owner WHERE owner.id=#{owner}
         ""","id",result,"team",team,"owner",owner);
    }
    index++;
   }
   String coverPrefix = c.get("cover").asText().replace("catalog-cover-", "editorial-announcement-").replace(".png", "");
   for (int n = 0; n < 3; n++) {
    String title = n == 0 ? "创作与投稿须知 · " + c.get("title").asText().split(" · ")[0]
        : n == 1 ? ("PUBLISHED".equals(state) ? "评审结果与作品展已开放" : "原创性与团队协作说明") : "后续展览安排（草稿）";
    String body = n == 0 ? c.get("description").asText()
        : n == 1 ? ("PUBLISHED".equals(state) ? "赛事已完成双评委评分，公开结果与作品可在详情和作品展查看。"
                : "请保留原创过程。组队投稿前核对成员，作品提交后名单锁定；收藏赛事不会自动报名。") : "后续展览时间待定。";
    Long articleCover = n < 2 ? file(admin, coverPrefix + (n == 0 ? "-brief.png" : "-followup.png"), "COVER") : null;
    db.exec("""
        INSERT INTO announcements(competition_id,title,content,published,author_id,cover_id)
        VALUES(#{competition},#{title},#{body},#{published},#{admin},#{cover})
        ""","competition",cid,"title",title,"body",body,"published",n < 2,"admin",admin,"cover",articleCover);
   }
  }
  long galleryCover = file(admin, "editorial-news-gallery.png", "COVER");
  db.exec("""
      INSERT INTO platform_news(title,content,author_id,published,published_at,cover_id)
      VALUES('公开作品展开放浏览','作品展汇集已公布赛事的公开作品。可以按类别筛选或搜索作品名，打开作品可查看海报、设计说明和发布结果。',#{author},1,NOW(),#{cover})
      """, "author", admin, "cover", galleryCover);
 }
}
