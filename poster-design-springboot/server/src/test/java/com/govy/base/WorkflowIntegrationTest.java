package com.govy.base;
import com.fasterxml.jackson.databind.*;
import com.govy.base.mapper.Database;
import com.govy.base.service.SmsGateway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.nio.file.*;import java.util.*;import java.util.concurrent.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doAnswer;
@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=classpath:schema.sql","app.seed=false"})
@AutoConfigureMockMvc @EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class WorkflowIntegrationTest {
 @Autowired MockMvc mvc;@Autowired Database db;@Autowired PasswordEncoder passwords;@Autowired ObjectMapper json;
 @MockitoBean SmsGateway smsGateway;
 String admin,student,student2,judge1,judge2;long adminId,s1,s2,j1,j2;
 final String password="Integration-Only!42";
 @BeforeEach void reset()throws Exception{
  for(String table:List.of("sms_challenges","verified_phones","user_profiles","work_likes","team_invitations","team_details","platform_news","award_certificates","notification_reads","competition_favorites","announcements","competition_results","reviews","judge_assignments","works","entries","team_members","teams","competitions","stored_files","users"))db.exec("DELETE FROM "+table);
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
 @Test void profileAndPasswordApplyOnlyToCurrentAccount() throws Exception {
  long avatar = file(student, "WORK"), other = file(student2, "WORK");
  Map<String, Object> profile = new HashMap<>(Map.of("displayName", "海报作者", "school", "示例大学",
      "email", "author@example.test", "phone", "", "gender", "", "avatarId", other));
  status(403, call("PUT", "/api/me/profile", student, profile));
  profile.put("avatarId", avatar);
  status(200, call("PUT", "/api/me/profile", student, profile));
  var personal = body(call("GET", "/api/me/profile", student, null));
  assertEquals("示例大学", personal.get("school").asText());
  assertEquals(avatar, personal.get("avatar_id").asLong());
  assertEquals("", body(call("GET", "/api/me/profile", student2, null)).get("email").asText());
  status(400, call("PUT", "/api/me/password", student, Map.of("currentPassword", "incorrect", "newPassword", "Replacement!42")));
  status(200, call("PUT", "/api/me/password", student, Map.of("currentPassword", password, "newPassword", "Replacement!42")));
  status(401, call("GET", "/api/me", student, null));
  status(401, call("POST", "/api/auth/login", null, Map.of("username", "student", "password", password)));
  status(200, call("POST", "/api/auth/login", null, Map.of("username", "student", "password", "Replacement!42")));
 }

 @Test void invitationsRequireRecipientConsentAndRespectLocking() throws Exception {
  long cid = competition();
  String team = "/api/competitions/" + cid + "/team";
  var created = call("POST", team, student, Map.of("name", "原型队"));
  status(201, created);
  assertEquals("", body(created).get("advisor").asText());
  status(200, call("PUT", team + "/advisor", student, Map.of("advisor", " 周老师\n李老师、周老师 ")));
  assertEquals("周老师、李老师", body(call("GET", team, student, null)).get("advisor").asText());
  status(201, call("POST", team + "/invitations", student, Map.of("username", "student2")));
  status(409, call("POST", team + "/invitations", student, Map.of("username", "student2")));
  assertTrue(body(call("GET", team, student2, null)).isEmpty());
  var inbox = body(call("GET", "/api/me/team-invitations", student2, null));
  assertEquals(1, inbox.size());
  String response = "/api/me/team-invitations/" + cid + "/" + inbox.get(0).get("id").asLong();
  status(404, call("PUT", response, student, Map.of("status", "ACCEPTED")));
  status(200, call("PUT", response, student, Map.of("status", "WITHDRAWN")));
  status(409, call("PUT", response, student2, Map.of("status", "ACCEPTED")));
  status(201, call("POST", team + "/invitations", student, Map.of("username", "student2")));
  status(200, call("PUT", response, student2, Map.of("status", "DECLINED")));
  status(201, call("POST", team + "/invitations", student, Map.of("username", "student2")));
  status(200, call("PUT", response, student2, Map.of("status", "ACCEPTED")));
  assertEquals(2, body(call("GET", team, student2, null)).get("members").size());
  assertEquals("周老师、李老师", body(call("GET", team, student2, null)).get("advisor").asText());
  status(403, call("PUT", team + "/advisor", student2, Map.of("advisor", "其他名字")));
  assertEquals("ACCEPTED", body(call("GET", "/api/me/team-invitations?sent=true", student, null)).get(0).get("status").asText());
  enter(cid);
  status(200, call("PUT", team + "/advisor", student, Map.of("advisor", "王老师\n李老师")));
  assertEquals("王老师、李老师", body(call("GET", team, student2, null)).get("advisor").asText());
  assertEquals("王老师、李老师", body(call("GET", "/api/admin/competitions/" + cid + "/teams", admin, null)).get(0).get("advisor").asText());
  assertEquals("王老师、李老师", body(call("GET", "/api/admin/teams", admin, null)).get("items").get(0).get("advisor").asText());
  db.exec("UPDATE competitions SET deadline='2020-01-01' WHERE id=#{id}","id",cid);
  status(409, call("PUT", team + "/advisor", student, Map.of("advisor", "周老师")));
 }

 @Test void publishedWorksSupportIdempotentLikesAndFrozenAwardCertificates() throws Exception {
  long cid = competition(), wid = enter(cid);
  String like = "/api/gallery/" + wid + "/like", certificate = "/api/me/certificates/" + wid + "/download";
  status(404, call("PUT", like, student2, null));
  status(404, call("GET", certificate, student, null));
  judging(cid);
  assign(cid, wid);
  String adminContest = "/api/admin/competitions/" + cid;
  status(409, call("POST", adminContest + "/apply-award-rules", admin, null));
  status(200, call("PUT", "/api/judge/assignments/" + assignment(wid, j1) + "/review", judge1, Map.of("score", 89, "comment", "完成")));
  status(200, call("PUT", "/api/judge/assignments/" + assignment(wid, j2) + "/review", judge2, Map.of("score", 91, "comment", "完成")));
  status(200, call("POST", adminContest + "/apply-award-rules", admin, null));
  assertEquals("一等奖", body(call("GET", adminContest + "/result-preview", admin, null)).get(0).get("award_label").asText());
  status(200, call("POST", adminContest + "/publish", admin, null));
  status(409, call("POST", adminContest + "/apply-award-rules", admin, null));
  status(401, call("PUT", like, null, null));
  assertEquals(1, body(call("PUT", like, student2, null)).get("like_count").asLong());
  assertEquals(1, body(call("PUT", like, student2, null)).get("like_count").asLong());
  assertTrue(body(call("GET", "/api/gallery/" + wid, student2, null)).get("liked").asBoolean());
  assertFalse(body(call("GET", "/api/gallery/" + wid, student, null)).get("liked").asBoolean());
  assertEquals(0, body(call("DELETE", like, student2, null)).get("like_count").asLong());
  status(404, call("GET", certificate, student2, null));
  var svg = call("GET", certificate, student, null);
  status(200, svg);
  assertTrue(svg.getResponse().getContentType().startsWith("image/svg+xml"));
  assertTrue(svg.getResponse().getHeader("Content-Disposition").startsWith("attachment"));
  assertTrue(svg.getResponse().getContentAsString().contains("一等奖"));
  db.exec("UPDATE users SET display_name='改后的名字' WHERE id=#{id}", "id", s1);
  assertEquals("student", body(call("GET", "/api/me/certificates", student, null)).get(0).get("recipient_names").asText());
 }

 @Test void publicNewsAndAdminOverviewFollowPublicationAndRole() throws Exception {
  String articleText = "发布后的公开内容".repeat(28);
  var draft = Map.of("title", "测试新闻", "content", articleText, "published", false);
  status(403, call("POST", "/api/admin/news", student, draft));
  long newsCover = file(admin, "COVER");
  status(403,call("POST","/api/admin/news",admin,Map.of("title","错误封面","content",articleText,"published",false,"coverId",file(student,"WORK"))));
  long id = body(call("POST", "/api/admin/news", admin, Map.of("title","测试新闻","content",articleText,"published",false,"coverId",newsCover))).get("id").asLong();
  String article = "/api/news/" + id;
  status(404, call("GET", article, null, null));
  assertEquals(0, body(call("GET", "/api/news", null, null)).get("total").asInt());
  status(200, call("PUT", "/api/admin/news/" + id, admin, Map.of("title", "测试新闻", "content", articleText, "published", true)));
  var publicNews = call("GET", "/api/news", null, null);status(200, publicNews);
  assertEquals(articleText.substring(0,180),body(publicNews).get("items").get(0).get("summary").asText());
  assertEquals(newsCover,body(publicNews).get("items").get(0).get("cover_id").asLong());
  var fullArticle = call("GET", article, null, null);status(200, fullArticle);
  assertEquals(articleText,body(fullArticle).get("content").asText());
  assertEquals(newsCover,body(fullArticle).get("cover_id").asLong());
  status(409, call("DELETE", "/api/admin/news/" + id, admin, null));
  status(403, call("GET", "/api/admin/overview", student, null));
  var dashboard = call("GET", "/api/admin/overview", admin, null);
  status(200, dashboard);
  assertEquals(1, body(dashboard).get("totals").get("news").asInt());
  status(200, call("PUT", "/api/admin/news/" + id, admin, Map.of("title","测试新闻","content",articleText,"published",false,"clearCover",true)));
  assertFalse(body(call("GET","/api/admin/news/"+id,admin,null)).hasNonNull("cover_id"));
  status(204, call("DELETE", "/api/admin/news/" + id, admin, null));
  status(404, call("GET", article, null, null));
 }

 @Test void verifiedPhoneSupportsBindingLoginAndResetWithoutCodeReuse() throws Exception {
  String phone = "13900000001";
  var inbox = new LinkedBlockingQueue<String>();
  doAnswer(invocation -> { inbox.offer(invocation.getArgument(1)); return null; }).when(smsGateway).sendCode(eq(phone), anyString());
  assertTrue(body(call("GET", "/api/auth/sms", null, null)).get("enabled").asBoolean());
  status(400, call("POST", "/api/me/sms/code", student, Map.of("phone",phone,"currentPassword","incorrect")));
  status(202, call("POST", "/api/me/sms/code", student, Map.of("phone",phone,"currentPassword",password)));
  String bindCode = inbox.poll(5, TimeUnit.SECONDS);
  assertNotNull(bindCode);
  Map<String, String> bind = Map.of("phone", phone, "code", bindCode, "currentPassword", password);
  status(400, call("PUT", "/api/me/sms/phone", student2, bind));
  status(200, call("PUT", "/api/me/sms/phone", student, bind));
  assertEquals("*******0001", body(call("GET", "/api/me/profile", student, null)).get("verified_phone").asText());
  status(400, call("PUT", "/api/me/sms/phone", student, bind));
  db.exec("UPDATE sms_challenges SET issued_at=NOW()-INTERVAL 61 SECOND WHERE phone=#{phone}", "phone", phone);
  status(202, call("POST", "/api/auth/sms/code", null, Map.of("phone",phone,"purpose","LOGIN")));
  String loginCode = inbox.poll(5, TimeUnit.SECONDS);
  assertNotNull(loginCode);
  status(400, call("POST", "/api/auth/sms/reset", null, Map.of("phone",phone,"code",loginCode,"newPassword","Replacement!42")));
  var authenticated = call("POST", "/api/auth/sms/login", null, Map.of("phone",phone,"code",loginCode));
  status(200, authenticated);
  String smsSession = body(authenticated).get("token").asText();
  status(400, call("POST", "/api/auth/sms/login", null, Map.of("phone",phone,"code",loginCode)));
  db.exec("UPDATE sms_challenges SET issued_at=NOW()-INTERVAL 61 SECOND WHERE phone=#{phone}", "phone", phone);
  status(202, call("POST", "/api/auth/sms/code", null, Map.of("phone",phone,"purpose","RESET")));
  String resetCode = inbox.poll(5, TimeUnit.SECONDS);
  assertNotNull(resetCode);
  status(200, call("POST", "/api/auth/sms/reset", null, Map.of("phone",phone,"code",resetCode,"newPassword","Replacement!42")));
  status(401, call("GET", "/api/me", smsSession, null));
  status(200, call("POST", "/api/auth/login", null, Map.of("username","student","password","Replacement!42")));
  String newPhone = "13900000002";
  doAnswer(invocation -> { inbox.offer(invocation.getArgument(1)); return null; }).when(smsGateway).sendCode(eq(newPhone), anyString());
  status(202, call("POST", "/api/auth/sms/code", null, Map.of("phone",newPhone,"purpose","REGISTER")));
  String registrationCode = inbox.poll(5, TimeUnit.SECONDS);
  assertNotNull(registrationCode);
  status(201, call("POST", "/api/auth/sms/register", null, Map.of("phone",newPhone,"code",registrationCode,
      "username","newstudent","displayName","新参赛者","password",password)));
  assertEquals(1, db.count("SELECT COUNT(*) FROM verified_phones WHERE phone=#{phone}", "phone", newPhone));
 }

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
  var jpeg=new java.io.ByteArrayOutputStream();
  var photo=new java.awt.image.BufferedImage(32,24,java.awt.image.BufferedImage.TYPE_INT_RGB);
  assertTrue(javax.imageio.ImageIO.write(photo,"jpeg",jpeg));
  var uploaded=mvc.perform(multipart("/api/files").file(new MockMultipartFile("file","poster.jpg","image/jpeg",jpeg.toByteArray())).header("Authorization","Bearer "+student)).andReturn();
  status(201,uploaded);
  long jpegId=body(uploaded).get("id").asLong();
  status(200,call("GET","/api/files/"+jpegId,student,null));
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
  status(401,call("GET","/api/admin/teams",null,null));
  status(403,call("GET","/api/admin/teams",student,null));
  status(403,call("GET","/api/admin/teams",judge1,null));
  var directory=mvc.perform(get("/api/admin/teams").param("q","共创").param("competitionId",String.valueOf(cid))
      .header("Authorization","Bearer "+admin)).andReturn();
  status(200,directory);
  var found=body(directory);
  assertEquals(1,found.get("total").asInt());
  assertEquals(cid,found.get("items").get(0).get("competition_id").asLong());
  assertEquals(2,found.get("items").get(0).get("member_count").asInt());
  assertTrue(found.get("items").get(0).get("submitted").asBoolean());
  assertEquals(0,body(call("GET","/api/admin/teams?competitionId="+(cid+1),admin,null)).get("total").asInt());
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
  var hiddenList=call("GET","/api/public-announcements",null,null);status(200,hiddenList);
  assertEquals(0,body(hiddenList).get("total").asInt());
  status(404,call("GET","/api/public-announcements/"+id,null,null));
  assertEquals(0,body(call("GET","/api/competitions/"+cid+"/announcements",null,null)).size());data.put("published",true);status(200,call("PUT","/api/admin/announcements/"+id,admin,data));
  var publicList=call("GET","/api/public-announcements",null,null);status(200,publicList);
  assertEquals(1,body(publicList).get("total").asInt());
  assertEquals(id,body(publicList).get("items").get(0).get("id").asLong());
  assertEquals(data.get("content"),body(publicList).get("items").get(0).get("summary").asText());
  assertFalse(body(publicList).get("items").get(0).hasNonNull("cover_id"));
  long cover=file(admin,"COVER");
  data.put("coverId",cover);
  status(200,call("PUT","/api/admin/announcements/"+id,admin,data));
  data.remove("coverId");
  status(200,call("PUT","/api/admin/announcements/"+id,admin,data));
  var publicDetail=call("GET","/api/public-announcements/"+id,null,null);
  status(200,publicDetail);
  assertEquals(cover,body(publicDetail).get("cover_id").asLong());
  assertEquals(1,body(call("GET","/api/competitions/"+cid+"/announcements",null,null)).size());status(409,call("DELETE","/api/admin/announcements/"+id,admin,null));
  data.put("clearCover",true);status(200,call("PUT","/api/admin/announcements/"+id,admin,data));
  assertFalse(body(call("GET","/api/public-announcements/"+id,null,null)).hasNonNull("cover_id"));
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

 @Test void favoritesAreIdempotentAndPrivate()throws Exception{
  long cid=competition();String path="/api/me/favorites/"+cid;
  status(401,call("PUT",path,null,null));
  status(200,call("PUT",path,student,null));status(200,call("PUT",path,student,null));
  assertTrue(body(call("GET",path,student,null)).get("saved").asBoolean());
  assertEquals(1,body(call("GET","/api/me/favorites",student,null)).get("total").asInt());
  assertEquals(0,body(call("GET","/api/me/favorites",student2,null)).get("total").asInt());
  status(200,call("DELETE",path,student2,null));assertTrue(body(call("GET",path,student,null)).get("saved").asBoolean());
  status(200,call("DELETE",path,student,null));status(200,call("DELETE",path,student,null));
  assertFalse(body(call("GET",path,student,null)).get("saved").asBoolean());
  db.exec("UPDATE competitions SET status='DRAFT' WHERE id=#{c}","c",cid);
  status(404,call("PUT",path,student,null));status(400,call("GET","/api/me/favorites?page=0",student,null));
 }
 @Test void galleryOnlyExposesPublishedResultsAndSupportsFilters()throws Exception{
  long cid=competition(),wid=enter(cid);
  assertEquals(0,body(call("GET","/api/gallery",null,null)).get("total").asInt());
  status(404,call("GET","/api/gallery/"+wid,null,null));
  judging(cid);assign(cid,wid);
  for(String token:List.of(judge1,judge2))status(200,call("PUT","/api/judge/assignments/"+assignment(wid,token.equals(judge1)?j1:j2)+"/review",token,Map.of("score",93,"comment","完整的设计说明")));
  status(200,call("PUT","/api/admin/competitions/"+cid+"/works/"+wid+"/award",admin,Map.of("label","一等奖")));
  status(200,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));
  var gallery=call("GET","/api/gallery?q=原创&category=文化&awarded=true",null,null);status(200,gallery);
  assertEquals(1,body(gallery).get("total").asInt());assertEquals(wid,body(gallery).get("items").get(0).get("work_id").asLong());
  assertEquals(0,body(call("GET","/api/gallery?category=影像",null,null)).get("total").asInt());
  var detail=call("GET","/api/gallery/"+wid,null,null);status(200,detail);assertTrue(body(detail).has("description"));assertFalse(body(detail).has("password_hash"));
  status(400,call("GET","/api/gallery?page=0",null,null));
 }
 @Test void inboxScopesAuditMessagesAndPersistsReadState()throws Exception{
  long cid=competition(),wid=enter(cid);
  status(200,call("PUT","/api/admin/competitions/"+cid+"/works/"+wid+"/audit",admin,Map.of("status","REJECTED","comment","需要补充原创说明")));
  var feed=body(call("GET","/api/me/notifications",student,null));assertEquals(1,feed.get("unread").asInt());
  String key=feed.get("items").get(0).get("key").asText();assertEquals("AUDIT",feed.get("items").get(0).get("kind").asText());
  assertEquals(0,body(call("GET","/api/me/notifications",student2,null)).get("unread").asInt());
  status(400,call("PUT","/api/me/notifications/read",student2,Map.of("keys",List.of(key))));
  status(200,call("PUT","/api/me/notifications/read",student,Map.of("keys",List.of(key))));
  status(200,call("PUT","/api/me/notifications/read",student,Map.of("keys",List.of(key,key))));
  assertEquals(0,body(call("GET","/api/me/notifications",student,null)).get("unread").asInt());
  status(200,call("PUT","/api/admin/competitions/"+cid+"/works/"+wid+"/audit",admin,Map.of("status","APPROVED","comment","补充后通过")));
  assertEquals(1,body(call("GET","/api/me/notifications",student,null)).get("unread").asInt());
  status(401,call("GET","/api/me/notifications",null,null));
 }
 @Test void watchedAnnouncementsAndDeadlinesDoNotBecomeGlobalSpam()throws Exception{
  long cid=competition();db.exec("UPDATE competitions SET deadline=DATE_ADD(NOW(),INTERVAL 2 DAY) WHERE id=#{c}","c",cid);
  db.exec("INSERT INTO announcements(competition_id,title,content,published,author_id) VALUES(#{c},'已发布公告','真实公告内容',1,#{a}),(#{c},'草稿不能外泄','内部内容',0,#{a})","c",cid,"a",adminId);
  assertEquals(0,body(call("GET","/api/me/notifications",student,null)).get("items").size());
  status(200,call("PUT","/api/me/favorites/"+cid,student,null));
  var feed=body(call("GET","/api/me/notifications",student,null));assertEquals(2,feed.get("items").size());
  assertFalse(feed.toString().contains("草稿不能外泄"));
  status(200,call("DELETE","/api/me/favorites/"+cid,student,null));
  assertEquals(0,body(call("GET","/api/me/notifications",student,null)).get("items").size());
 }
 @Test void galleryPaginationUsesStableOrderAndNoCrossPageDuplicates()throws Exception{
  long cid=competition(),wid=enter(cid);judging(cid);assign(cid,wid);
  db.exec("INSERT INTO reviews(assignment_id,score,comment) SELECT id,90,'测试评分' FROM judge_assignments WHERE work_id=#{w}","w",wid);
  status(200,call("POST","/api/admin/competitions/"+cid+"/publish",admin,null));
  long fid=Database.id(db.one("SELECT file_id FROM works WHERE id=#{w}","w",wid),"file_id");
  for(int i=0;i<13;i++){
   long u=user("gallery_user"+i,"PARTICIPANT"),e=db.insert("INSERT INTO entries(competition_id,user_id) VALUES(#{c},#{u})","c",cid,"u",u);
   long w=db.insert("INSERT INTO works(entry_id,title,description,file_id,audit_status) VALUES(#{e},#{t},'分页测试说明',#{f},'APPROVED')","e",e,"t","分页作品"+i,"f",fid);
   db.exec("INSERT INTO competition_results(competition_id,work_id,average_score,rank_no) VALUES(#{c},#{w},80,#{rank})","c",cid,"w",w,"rank",i+2);
  }
  var first=body(call("GET","/api/gallery?page=1",null,null));var second=body(call("GET","/api/gallery?page=2",null,null));
  assertEquals(14,first.get("total").asInt());assertEquals(12,first.get("items").size());assertEquals(2,second.get("items").size());
  Set<Long> ids=new HashSet<>();for(var row:first.get("items"))assertTrue(ids.add(row.get("work_id").asLong()));for(var row:second.get("items"))assertTrue(ids.add(row.get("work_id").asLong()));
 }
}
