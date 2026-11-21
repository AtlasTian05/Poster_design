package com.govy.base;
import com.fasterxml.jackson.databind.*;
import com.govy.base.mapper.Database;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.*;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.*;import java.util.*;import java.util.concurrent.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=classpath:schema.sql","app.seed=false"})
@AutoConfigureMockMvc @EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class WorkflowIntegrationTest {
 @Autowired MockMvc mvc;@Autowired Database db;@Autowired PasswordEncoder passwords;@Autowired ObjectMapper json;
 String admin,student,student2,judge1,judge2;long adminId,s1,s2,j1,j2;
 final String password="Integration-Only!42";
 @BeforeEach void reset()throws Exception{
  for(String table:List.of("announcements","competition_results","reviews","judge_assignments","works","entries","team_members","teams","competitions","stored_files","users"))db.exec("DELETE FROM "+table);
  adminId=user("admin","ADMIN");s1=user("student","PARTICIPANT");s2=user("student2","PARTICIPANT");j1=user("judge1","JUDGE");j2=user("judge2","JUDGE");
  admin=login("admin");student=login("student");student2=login("student2");judge1=login("judge1");judge2=login("judge2");
 }
 long user(String name,String role){return db.insert("INSERT INTO users(username,display_name,role,password_hash) VALUES(#{n},#{n},#{r},#{p})","n",name,"r",role,"p",passwords.encode(password));}
 String login(String user)throws Exception{return body(call("POST","/api/auth/login",null,Map.of("username",user,"password",password))).get("token").asText();}
 MvcResult call(String method,String path,String token,Object data)throws Exception{
  var r=switch(method){case "POST"->post(path);case "PUT"->put(path);case "DELETE"->delete(path);default->get(path);};
  if(token!=null)r.header("Authorization","Bearer "+token);if(data!=null)r.contentType("application/json").content(json.writeValueAsBytes(data));return mvc.perform(r).andReturn();
 }
 JsonNode body(MvcResult r)throws Exception{return json.readTree(r.getResponse().getContentAsByteArray());}
 void status(int expected,MvcResult r){assertEquals(expected,r.getResponse().getStatus(),new String(r.getResponse().getContentAsByteArray(),java.nio.charset.StandardCharsets.UTF_8));}
 long file(String token,String purpose)throws Exception{
  byte[] png=getClass().getResourceAsStream("/seed/poster0.png").readAllBytes();
  var r=mvc.perform(multipart("/api/files").file(new MockMultipartFile("file","poster.png","image/png",png)).param("purpose",purpose).header("Authorization","Bearer "+token)).andReturn();status(201,r);return body(r).get("id").asLong();
 }
 long competition()throws Exception{
  long cover=file(admin,"COVER");var r=call("POST","/api/admin/competitions",admin,Map.of("title","集成测试赛事","category","文化","description","测试原创海报征集","deadline","2099-01-01T12:00:00","coverId",cover));status(201,r);long id=body(r).get("id").asLong();status(200,call("POST","/api/admin/competitions/"+id+"/open",admin,null));return id;
 }
 Map<String,Object> work(long file){return Map.of("title","原创作品","description","表达主题的几何语言","fileId",file);}
 long enter(long cid)throws Exception{var r=call("POST","/api/competitions/"+cid+"/entries",student,work(file(student,"WORK")));status(201,r);return body(r).get("workId").asLong();}
 void judging(long cid)throws Exception{for(var w:db.list("SELECT w.id FROM works w JOIN entries e ON e.id=w.entry_id WHERE e.competition_id=#{cid}","cid",cid))status(200,call("PUT","/api/admin/competitions/"+cid+"/works/"+w.get("id")+"/audit",admin,Map.of("status","APPROVED","comment","审核通过")));db.exec("UPDATE competitions SET deadline='2020-01-01' WHERE id=#{id}","id",cid);status(200,call("POST","/api/admin/competitions/"+cid+"/start-judging",admin,null));}
 void assign(long cid,long wid)throws Exception{status(200,call("PUT","/api/admin/competitions/"+cid+"/works/"+wid+"/assignments",admin,Map.of("judgeIds",List.of(j1,j2))));}
 long assignment(long wid,long judge){return Database.id(db.one("SELECT id FROM judge_assignments WHERE work_id=#{w} AND judge_id=#{j}","w",wid,"j",judge),"id");}
 @Test void completeWorkflowAndFreeze()throws Exception{
  long cid=competition(),wid=enter(cid);judging(cid);assign(cid,wid);
  String a="/api/judge/assignments/"+assignment(wid,j1)+"/review",b="/api/judge/assignments/"+assignment(wid,j2)+"/review";
  status(400,call("PUT",a,judge1,Map.of("score",101,"comment","越界")));
  status(403,call("PUT",a,judge2,Map.of("score",90,"comment","错误分配")));
  status(200,call("PUT",a,judge1,Map.of("score",90.25,"comment","表达明确")));
  status(409,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));
  status(200,call("PUT",b,judge2,Map.of("score",89.75,"comment","构图完整")));
  status(200,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));
  var result=call("GET","/api/competitions/"+cid+"/results",null,null);status(200,result);assertEquals(90.0,body(result).get(0).get("average_score").asDouble());
  status(409,call("PUT",a,judge1,Map.of("score",99,"comment","不应再改")));
  status(409,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));
 }
 @Test void rolesOwnershipAndDeadline()throws Exception{
  status(401,call("GET","/api/me",null,null));status(403,call("GET","/api/admin/competitions",student,null));
  long cid=competition(),f=file(student,"WORK");
  status(403,call("POST","/api/competitions/"+cid+"/entries",student2,work(f)));
  status(201,call("POST","/api/competitions/"+cid+"/entries",student,work(f)));
  status(409,call("POST","/api/competitions/"+cid+"/entries",student,work(f)));
  long eid=Database.id(db.one("SELECT id FROM entries WHERE user_id=#{u}","u",s1),"id");
  status(403,call("PUT","/api/me/entries/"+eid+"/work",student2,work(f)));
  db.exec("UPDATE competitions SET deadline='2020-01-01' WHERE id=#{id}","id",cid);
  status(409,call("PUT","/api/me/entries/"+eid+"/work",student,work(f)));
 }
 @Test void privateFilesAndInvalidImages()throws Exception{
  long f=file(student,"WORK");status(403,call("GET","/api/files/"+f,null,null));status(403,call("GET","/api/files/"+f,student2,null));status(403,call("GET","/api/files/"+f,judge1,null));status(200,call("GET","/api/files/"+f,student,null));
  for(String fake:List.of("<svg xmlns='http://www.w3.org/2000/svg'/>","not an image")){
   var r=mvc.perform(multipart("/api/files").file(new MockMultipartFile("file","fake.png","image/png",fake.getBytes())).header("Authorization","Bearer "+student)).andReturn();status(400,r);
  }
  var role=call("POST","/api/auth/register",null,Map.of("username","new_user","password","New-User!42","displayName","新参赛者","role","ADMIN"));status(201,role);assertEquals("PARTICIPANT",body(role).get("role").asText());
 }
 @Test void concurrentDuplicateEntryHasOneWinner()throws Exception{
  long cid=competition(),f=file(student,"WORK");var pool=Executors.newFixedThreadPool(2);
  try{var tasks=List.<Callable<Integer>>of(()->call("POST","/api/competitions/"+cid+"/entries",student,work(f)).getResponse().getStatus(),()->call("POST","/api/competitions/"+cid+"/entries",student,work(f)).getResponse().getStatus());var result=pool.invokeAll(tasks);var codes=new ArrayList<Integer>();for(var future:result)codes.add(future.get());Collections.sort(codes);assertEquals(List.of(201,409),codes);assertEquals(1,db.count("SELECT COUNT(*) FROM entries"));assertEquals(1,db.count("SELECT COUNT(*) FROM works"));}finally{pool.shutdownNow();}
 }
 @Autowired com.govy.base.service.impl.WorkServiceImpl workService;
 @Test void failedWorkInsertRollsBackEntry()throws Exception{
  long cid=competition(),f=file(student,"WORK");
  var jwt=org.springframework.security.oauth2.jwt.Jwt.withTokenValue("service-test").header("alg","HS256").subject(Long.toString(s1)).build();
  var authentication=new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(jwt,List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_PARTICIPANT")));
  org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(authentication);
  try{assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->workService.saveWorkAndEnlist(cid,new com.govy.model.Requests.Work("x".repeat(100),"用于验证数据库异常回滚",f)));assertEquals(0,db.count("SELECT COUNT(*) FROM entries"));assertEquals(0,db.count("SELECT COUNT(*) FROM works"));}finally{org.springframework.security.core.context.SecurityContextHolder.clearContext();}
 }
 @Test void teamSubmissionSharedAccessAndRosterFreeze()throws Exception{
  long cid=competition(),f=file(student,"WORK");String base="/api/competitions/"+cid+"/team";
  var created=call("POST",base,student,Map.of("name","共创小队"));status(201,created);
  String code=body(created).get("invite_code").asText();
  status(409,call("POST","/api/competitions/"+cid+"/entries",student,work(f)));
  status(200,call("POST",base+"/join",student2,Map.of("code",code)));
  status(403,call("POST","/api/competitions/"+cid+"/entries",student2,work(file(student2,"WORK"))));
  var submitted=call("POST","/api/competitions/"+cid+"/entries",student,work(f));status(201,submitted);long wid=body(submitted).get("workId").asLong();
  var mine=body(call("GET","/api/me/entries",student2,null));assertEquals(1,mine.size());assertEquals("共创小队",mine.get(0).get("team_name").asText());assertEquals(0,mine.get(0).get("can_edit").asInt());
  long eid=mine.get(0).get("entry_id").asLong();status(200,call("GET","/api/files/"+f,student2,null));status(403,call("GET","/api/files/"+f,judge1,null));
  status(403,call("PUT","/api/me/entries/"+eid+"/work",student2,work(f)));
  status(200,call("PUT","/api/me/entries/"+eid+"/work",student,work(f)));
  status(409,call("POST",base+"/leave",student2,null));status(409,call("DELETE",base,student,null));
  judging(cid);assign(cid,wid);
  status(200,call("PUT","/api/judge/assignments/"+assignment(wid,j1)+"/review",judge1,Map.of("score",92,"comment","团队创意完整")));
  status(200,call("PUT","/api/judge/assignments/"+assignment(wid,j2)+"/review",judge2,Map.of("score",90,"comment","视觉语言清楚")));
  status(200,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));
  var result=body(call("GET","/api/competitions/"+cid+"/results",null,null));assertEquals("共创小队",result.get(0).get("display_name").asText());assertEquals(91,result.get(0).get("average_score").asDouble());
 }
 @Test void teamInvitationRenewalAndMembershipRules()throws Exception{
  long cid=competition();String base="/api/competitions/"+cid+"/team";
  status(401,call("GET",base,null,null));status(403,call("POST",base,judge1,Map.of("name","非法队伍")));
  var created=call("POST",base,student,Map.of("name","初始队伍"));status(201,created);String old=body(created).get("invite_code").asText();
  status(200,call("POST",base+"/invite-code",student,null));
  status(404,call("POST",base+"/join",student2,Map.of("code",old)));
  String code=body(call("GET",base,student,null)).get("invite_code").asText();status(200,call("POST",base+"/join",student2,Map.of("code",code)));
  status(409,call("POST",base,student2,Map.of("name","重复入队")));status(403,call("PUT",base,student2,Map.of("name","越权改名")));
  status(200,call("PUT",base,student,Map.of("name","新队名")));status(200,call("DELETE",base+"/members/"+s2,student,null));
  assertEquals(0,body(call("GET",base,student2,null)).size());status(200,call("POST",base+"/join",student2,Map.of("code",code)));
  status(200,call("POST",base+"/leave",student2,null));status(200,call("DELETE",base,student,null));
  assertEquals(0,db.count("SELECT COUNT(*) FROM teams"));
  enter(cid);status(409,call("POST",base,student,Map.of("name","重复参赛")));
 }
 @Test void concurrentLastTeamSlotHasOneWinner()throws Exception{
  long cid=competition();String base="/api/competitions/"+cid+"/team";String code=body(call("POST",base,student,Map.of("name","四人队伍"))).get("invite_code").asText();
  user("third","PARTICIPANT");user("fourth","PARTICIPANT");user("fifth","PARTICIPANT");String third=login("third"),fourth=login("fourth"),fifth=login("fifth");
  status(200,call("POST",base+"/join",student2,Map.of("code",code)));status(200,call("POST",base+"/join",third,Map.of("code",code)));
  var pool=Executors.newFixedThreadPool(2);try{var tasks=List.<Callable<Integer>>of(()->call("POST",base+"/join",fourth,Map.of("code",code)).getResponse().getStatus(),()->call("POST",base+"/join",fifth,Map.of("code",code)).getResponse().getStatus());var codes=new ArrayList<Integer>();for(var f:pool.invokeAll(tasks))codes.add(f.get());Collections.sort(codes);assertEquals(List.of(200,409),codes);assertEquals(4,db.count("SELECT COUNT(*) FROM team_members"));}finally{pool.shutdownNow();}
 }
 @Test void auditGateResubmissionAndAwardsSnapshot()throws Exception{
  long cid=competition(),wid=enter(cid);String base="/api/admin/competitions/"+cid;
  db.exec("UPDATE competitions SET deadline='2020-01-01' WHERE id=#{id}","id",cid);
  status(409,call("POST",base+"/start-judging",admin,null));
  status(400,call("PUT",base+"/works/"+wid+"/audit",admin,Map.of("status","REJECTED","comment","")));
  status(200,call("PUT",base+"/works/"+wid+"/audit",admin,Map.of("status","REJECTED","comment","主题不符，请修改")));
  assertEquals("主题不符，请修改",body(call("GET","/api/me/entries",student,null)).get(0).get("audit_comment").asText());
  db.exec("UPDATE competitions SET deadline='2099-01-01' WHERE id=#{id}","id",cid);
  long eid=Database.id(db.one("SELECT entry_id FROM works WHERE id=#{id}","id",wid),"entry_id");
  status(200,call("PUT","/api/me/entries/"+eid+"/work",student,work(file(student,"WORK"))));
  assertEquals("PENDING",db.one("SELECT audit_status FROM works WHERE id=#{id}","id",wid).get("audit_status"));
  judging(cid);assign(cid,wid);status(409,call("PUT",base+"/works/"+wid+"/audit",admin,Map.of("status","REJECTED","comment","已分配，不可退回")));
  status(200,call("PUT",base+"/works/"+wid+"/award",admin,Map.of("label","一等奖")));
  status(200,call("PUT","/api/judge/assignments/"+assignment(wid,j1)+"/review",judge1,Map.of("score",90,"comment","完成度较高")));
  status(200,call("PUT","/api/judge/assignments/"+assignment(wid,j2)+"/review",judge2,Map.of("score",92,"comment","主题明确")));
  status(200,call("POST",base+"/publish",admin,null));
  assertEquals("一等奖",body(call("GET","/api/competitions/"+cid+"/results",null,null)).get(0).get("award_label").asText());
  status(409,call("PUT",base+"/works/"+wid+"/award",admin,Map.of("label","二等奖")));
 }
 @Test void announcementsPublicationAndAuthorization()throws Exception{
  long cid=competition();var data=new HashMap<String,Object>();data.put("competitionId",cid);data.put("title","投稿说明更新");data.put("content","请提交原创设计，注意图片格式。");data.put("published",false);
  status(403,call("POST","/api/admin/announcements",student,data));var create=call("POST","/api/admin/announcements",admin,data);status(201,create);long id=body(create).get("id").asLong();
  assertEquals(0,body(call("GET","/api/competitions/"+cid+"/announcements",null,null)).size());data.put("published",true);status(200,call("PUT","/api/admin/announcements/"+id,admin,data));
  assertEquals(1,body(call("GET","/api/competitions/"+cid+"/announcements",null,null)).size());status(409,call("DELETE","/api/admin/announcements/"+id,admin,null));
  data.put("published",false);status(200,call("PUT","/api/admin/announcements/"+id,admin,data));status(200,call("DELETE","/api/admin/announcements/"+id,admin,null));
 }
 @Test void managedAccountsAndDisabledJudgeGuards()throws Exception{
  status(403,call("GET","/api/admin/users",student,null));
  var r=call("POST","/api/admin/users",admin,Map.of("username","newjudge","password",password,"displayName","新增评委","role","JUDGE"));status(201,r);long uid=body(r).get("id").asLong();String token=login("newjudge");
  status(200,call("PUT","/api/admin/users/"+uid+"/enabled",admin,Map.of("enabled",false)));status(401,call("GET","/api/me",token,null));status(401,call("POST","/api/auth/login",null,Map.of("username","newjudge","password",password)));
  status(409,call("PUT","/api/admin/users/"+adminId+"/enabled",admin,Map.of("enabled",false)));
  long cid=competition(),wid=enter(cid);judging(cid);assign(cid,wid);status(409,call("PUT","/api/admin/users/"+j1+"/enabled",admin,Map.of("enabled",false)));
  var list=body(call("GET","/api/admin/users?q=newjudge&role=JUDGE",admin,null));assertEquals(1,list.size());assertFalse(list.get(0).has("password_hash"));
 }
 @Test void recommendationsUsePreferencesAndEditorialSelection()throws Exception{
  long first=competition(),second=competition();enter(first);
  var rows=body(call("GET","/api/competitions/recommendations",student,null));assertEquals(1,rows.size());assertEquals(second,rows.get(0).get("id").asLong());assertEquals("与你的参赛类别相近",rows.get(0).get("recommendation_reason").asText());
  status(200,call("PUT","/api/admin/competitions/"+second+"/featured",admin,Map.of("featured",true)));
  rows=body(call("GET","/api/competitions/recommendations",null,null));assertEquals(second,rows.get(0).get("id").asLong());assertEquals("编辑精选",rows.get(0).get("recommendation_reason").asText());
  db.exec("UPDATE competitions SET deadline='2020-01-01' WHERE id=#{id}","id",second);rows=body(call("GET","/api/competitions/recommendations",student,null));assertEquals(0,rows.size());
 }
 @Test void tiedWorksUseStandardCompetitionRanks()throws Exception{
  long cid=competition();user("third","PARTICIPANT");String third=login("third");var ids=new ArrayList<Long>();
  for(String token:List.of(student,student2,third)){var r=call("POST","/api/competitions/"+cid+"/entries",token,work(file(token,"WORK")));status(201,r);ids.add(body(r).get("workId").asLong());}
  judging(cid);
  for(int n=0;n<ids.size();n++){long wid=ids.get(n);assign(cid,wid);int score=n<2?90:80;status(200,call("PUT","/api/judge/assignments/"+assignment(wid,j1)+"/review",judge1,Map.of("score",score,"comment","排名测试")));status(200,call("PUT","/api/judge/assignments/"+assignment(wid,j2)+"/review",judge2,Map.of("score",score,"comment","排名测试")));}
  status(200,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));var rows=body(call("GET","/api/competitions/"+cid+"/results",null,null));assertEquals(List.of(1,1,3),List.of(rows.get(0).get("rank_no").asInt(),rows.get(1).get("rank_no").asInt(),rows.get(2).get("rank_no").asInt()));
 }
 @Test void concurrentFinalScoreAndPublicationNeverPartiallyPublish()throws Exception{
  long cid=competition(),wid=enter(cid);judging(cid);assign(cid,wid);
  status(200,call("PUT","/api/judge/assignments/"+assignment(wid,j1)+"/review",judge1,Map.of("score",90,"comment","第一位完成")));
  var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
  try{var score=pool.submit(()->{gate.await();return call("PUT","/api/judge/assignments/"+assignment(wid,j2)+"/review",judge2,Map.of("score",92,"comment","最后一位完成"));});var publish=pool.submit(()->{gate.await();return call("POST","/api/admin/competitions/"+cid+"/publish",admin,null);});gate.countDown();status(200,score.get());int result=publish.get().getResponse().getStatus();assertTrue(result==200||result==409);
   if(result==409){assertEquals(0,db.count("SELECT COUNT(*) FROM competition_results"));status(200,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));}
   assertEquals(1,db.count("SELECT COUNT(*) FROM competition_results"));assertEquals(91,body(call("GET","/api/competitions/"+cid+"/results",null,null)).get(0).get("average_score").asDouble());
  }finally{pool.shutdownNow();}
 }
}
