package com.govy.base.config;
import com.govy.base.mapper.Database;
import org.springframework.boot.ApplicationArguments;import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;import java.nio.file.*;import java.time.*;
/** Local, explicitly enabled fictional fixtures. Never runs on a populated database. */
@Component @ConditionalOnProperty(name="app.seed",havingValue="true")
public class Bootstrap implements ApplicationRunner {
 private final Database db;private final PasswordEncoder passwords;private final Path root;private final String password;
 public Bootstrap(Database db,PasswordEncoder passwords,@Value("${app.storage}") String root,@Value("${app.seed-password}") String password){this.db=db;this.passwords=passwords;this.root=Path.of(root);this.password=password;}
 private long user(String login,String name,String role){return db.insert("INSERT INTO users(username,display_name,role,password_hash) VALUES(#{login},#{name},#{role},#{password})","login",login,"name",name,"role",role,"password",passwords.encode(password));}
 private long file(long owner,int index,String purpose,String key)throws Exception{try(var in=new ClassPathResource("seed/poster"+index+".png").getInputStream()){Files.copy(in,root.resolve(key),StandardCopyOption.REPLACE_EXISTING);}return db.insert("INSERT INTO stored_files(owner_id,storage_key,purpose,byte_size) VALUES(#{owner},#{key},#{purpose},#{size})","owner",owner,"key",key,"purpose",purpose,"size",Files.size(root.resolve(key)));}
 @Override @Transactional public void run(ApplicationArguments args)throws Exception{
  if(db.count("SELECT COUNT(*) FROM users")>0)return;
  if(password.length()<8)throw new IllegalArgumentException("APP_SEED_PASSWORD must contain 8 characters");
  Files.createDirectories(root);long admin=user("admin","赛事管理","ADMIN"),student=user("student","山禾","PARTICIPANT"),student2=user("student2","青石","PARTICIPANT"),j1=user("judge1","评审甲","JUDGE"),j2=user("judge2","评审乙","JUDGE");
  String[] titles={"城市共生 · 公益海报征集","字里江南 · 字体设计季","绿色回响 · 可持续视觉","光影之间 · 影像海报展","校园新声 · 青年创意计划","纸上山海 · 文化海报设计"};
  String[] categories={"公益","字体","公益","影像","校园","文化"};
  String[] states={"OPEN","OPEN","JUDGING","PUBLISHED","OPEN","OPEN"};
  for(int i=0;i<6;i++){
   long cover=file(admin,i,"COVER","seed-cover-"+i+".png");
   long cid=db.insert("INSERT INTO competitions(title,category,description,deadline,cover_id,status) VALUES(#{title},#{category},#{description},#{deadline},#{cover},#{status})","title",titles[i],"category",categories[i],"description","以视觉设计回应日常生活，在图形、文字与色彩之间建立新的表达。围绕赛事主题独立创作一张原创海报，作品应具有完整的视觉语言与明确的设计立意。\n\n投稿要求：PNG 或 JPEG 格式，文件不超过 8 MB，个人或2—4人团队限投一份作品，由投稿者或队长统一提交。请填写作品名称与设计说明，投稿截止前可修改。\n\n评审规则：每份作品由两位评委独立评分，按平均分排名，同分并列。作品与评审结果在正式发布后公开。","deadline",LocalDateTime.now().plusDays(i==2||i==3?-2:14+i*3),"cover",cover,"status",states[i]);
   if(i==2||i==3)for(int n=0;n<(i==3?2:1);n++){
    long owner=n==0?student2:student;long f=file(owner,i,"WORK","seed-work-"+i+"-"+n+".png");long entry=db.insert("INSERT INTO entries(competition_id,user_id) VALUES(#{cid},#{uid})","cid",cid,"uid",owner);long work=db.insert("INSERT INTO works(entry_id,title,description,file_id,audit_status) VALUES(#{entry},#{title},#{description},#{file},'APPROVED')","entry",entry,"title",n==0?"在光中相遇":"光的切面","description","通过几何图形的重复与对比，呈现光线与空间之间的节奏。","file",f);
    for(long judge:new long[]{j1,j2}){long a=db.insert("INSERT INTO judge_assignments(work_id,judge_id) VALUES(#{w},#{j})","w",work,"j",judge);if(i==3)db.insert("INSERT INTO reviews(assignment_id,score,comment) VALUES(#{id},#{score},'构图完整，主题表达清晰。')","id",a,"score",n==0?92:88);}
    if(i==3)db.insert("INSERT INTO competition_results(competition_id,work_id,average_score,rank_no) VALUES(#{c},#{w},#{score},#{rank})","c",cid,"w",work,"score",n==0?92:88,"rank",n+1);
   }
  }
 }
}
