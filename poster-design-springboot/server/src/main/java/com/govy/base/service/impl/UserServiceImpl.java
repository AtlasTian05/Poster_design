package com.govy.base.service.impl;
import com.govy.base.mapper.Database;
import com.govy.model.Requests.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.govy.common.BusinessException.require;
@Service public class UserServiceImpl {
 private final Database db;private final PasswordEncoder passwords;private final JwtEncoder encoder;
 public UserServiceImpl(Database db,PasswordEncoder passwords,JwtEncoder encoder){this.db=db;this.passwords=passwords;this.encoder=encoder;}
 public Map<String,Object> register(Register r){
  require(validPasswordLength(r.password()),400,"密码不能超过 72 个 UTF-8 字节");
  long id=db.insert("INSERT INTO users(username,password_hash,display_name,role) VALUES(#{username},#{password},#{name},'PARTICIPANT')","username",r.username().toLowerCase(Locale.ROOT),"password",passwords.encode(r.password()),"name",r.displayName());return profile(id);
 }
 @Transactional
 public Map<String, Object> registerWithVerifiedPhone(Register input, String phone) {
  require(db.count("SELECT COUNT(*) FROM verified_phones WHERE phone=#{phone}", "phone", phone) == 0,
      409, "该手机号已绑定账号，请登录或找回密码");
  var account = register(input);
  db.exec("INSERT INTO verified_phones(user_id,phone) VALUES(#{id},#{phone})",
      "id", account.get("id"), "phone", phone);
  return account;
 }
 public Map<String,Object> profile(long id){var u=db.one("SELECT id,username,display_name,role FROM users WHERE id=#{id} AND enabled=1","id",id);require(u!=null,401,"账号不可用");return u;}
 public Map<String,Object> login(Login r){
  var u=db.one("SELECT u.*,COALESCE(p.credential_version,0) credential_version FROM users u LEFT JOIN user_profiles p ON p.user_id=u.id WHERE u.username=#{username}","username",r.username().toLowerCase(Locale.ROOT));
  require(u!=null&&validPasswordLength(r.password())&&passwords.matches(r.password(),(String)u.get("password_hash"))&&((Number)u.get("enabled")).intValue()==1,401,"账号或密码不正确");
  return sessionFor(u);
 }

 public Map<String,Object> loginWithVerifiedPhone(long id, String phone) {
  var user = db.one("""
      SELECT u.id,COALESCE(p.credential_version,0) credential_version
      FROM verified_phones v JOIN users u ON u.id=v.user_id LEFT JOIN user_profiles p ON p.user_id=u.id
      WHERE v.phone=#{phone} AND v.user_id=#{id} AND u.enabled=1
      """, "phone", phone, "id", id);
  require(user != null, 400, "验证码无效，请重新获取");
  return sessionFor(user);
 }

 private Map<String,Object> sessionFor(Map<String,Object> u) {
  var now=Instant.now();var claims=JwtClaimsSet.builder().issuer("poster-competition").subject(u.get("id").toString()).issuedAt(now).expiresAt(now.plusSeconds(7200)).claim("credential_version", u.get("credential_version")).build();
  String token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
  return Map.of("token",token,"user",profile(Database.id(u,"id")),"expiresIn",7200);
 }

 public Map<String, Object> profileDetails(long id) {
  var row = db.one("""
      SELECT u.id,u.username,u.display_name,u.role,COALESCE(p.school,'') school,
             COALESCE(p.email,'') email,COALESCE(p.phone,'') phone,
             COALESCE(p.gender,'') gender,p.avatar_id,CONCAT('*******',RIGHT(v.phone,4)) verified_phone
      FROM users u LEFT JOIN user_profiles p ON p.user_id=u.id LEFT JOIN verified_phones v ON v.user_id=u.id
      WHERE u.id=#{id} AND u.enabled=1
      """, "id", id);
  require(row != null, 401, "账号不可用");
  return row;
 }

 @Transactional
 public Map<String, Object> updateProfile(long id, ProfileUpdate input) {
  lockActiveUser(id);
  if (input.avatarId() != null) {
   require(db.count("SELECT COUNT(*) FROM stored_files WHERE id=#{file} AND owner_id=#{id} AND purpose='WORK'",
       "file", input.avatarId(), "id", id) == 1, 403, "只能使用本人上传的图片");
  }
  db.exec("UPDATE users SET display_name=#{name} WHERE id=#{id}", "name", input.displayName().trim(), "id", id);
  db.exec("""
      INSERT INTO user_profiles(user_id,school,email,phone,gender,avatar_id)
      VALUES(#{id},#{school},#{email},#{phone},#{gender},#{avatar})
      ON DUPLICATE KEY UPDATE school=#{school},email=#{email},phone=#{phone},gender=#{gender},avatar_id=#{avatar}
      """, "id", id, "school", input.school().trim(), "email", input.email().trim(), "phone", input.phone().trim(),
      "gender", input.gender(), "avatar", input.avatarId());
  return profileDetails(id);
 }

 @Transactional
 public void changePassword(long id, PasswordChange input) {
  var user = lockActiveUser(id);
  verifyPassword(user, input.currentPassword());
  require(!input.currentPassword().equals(input.newPassword()), 400, "新密码必须与当前密码不同");
  replacePassword(id, input.newPassword());
 }

 public void verifyPassword(long id, String currentPassword) {
  var user = db.one("SELECT password_hash FROM users WHERE id=#{id} AND enabled=1", "id", id);
  require(user != null, 401, "账号不可用");
  verifyPassword(user, currentPassword);
 }

 @Transactional
 public void bindPhone(long id, String phone, String currentPassword) {
  verifyPassword(lockActiveUser(id), currentPassword);
  require(db.count("SELECT COUNT(*) FROM verified_phones WHERE phone=#{phone} AND user_id<>#{id}",
      "phone", phone, "id", id) == 0, 409, "该手机号已绑定其他账号");
  if (db.count("SELECT COUNT(*) FROM verified_phones WHERE user_id=#{id}", "id", id) == 0) {
   db.exec("INSERT INTO verified_phones(user_id,phone) VALUES(#{id},#{phone})", "id", id, "phone", phone);
  } else {
   db.exec("UPDATE verified_phones SET phone=#{phone} WHERE user_id=#{id}", "id", id, "phone", phone);
  }
 }

 @Transactional
 public void resetPassword(long id, String phone, String newPassword) {
  lockActiveUser(id);
  require(db.count("SELECT COUNT(*) FROM verified_phones WHERE user_id=#{id} AND phone=#{phone}",
      "id", id, "phone", phone) == 1, 400, "验证码无效，请重新获取");
  replacePassword(id, newPassword);
 }

 private void verifyPassword(Map<String, Object> user, String currentPassword) {
  require(validPasswordLength(currentPassword) && passwords.matches(currentPassword, (String) user.get("password_hash")),
      400, "当前密码不正确");
 }

 private void replacePassword(long id, String newPassword) {
  require(validPasswordLength(newPassword), 400, "新密码不能超过 72 个 UTF-8 字节");
  db.exec("UPDATE users SET password_hash=#{password} WHERE id=#{id}", "password", passwords.encode(newPassword), "id", id);
  db.exec("""
      INSERT INTO user_profiles(user_id,credential_version) VALUES(#{id},1)
      ON DUPLICATE KEY UPDATE credential_version=credential_version+1
      """, "id", id);
 }

 private Map<String, Object> lockActiveUser(long id) {
  var user = db.one("SELECT password_hash FROM users WHERE id=#{id} AND enabled=1 FOR UPDATE", "id", id);
  require(user != null, 401, "账号不可用");
  return user;
 }

 private boolean validPasswordLength(String password) {
  return password.getBytes(StandardCharsets.UTF_8).length <= 72;
 }
}
