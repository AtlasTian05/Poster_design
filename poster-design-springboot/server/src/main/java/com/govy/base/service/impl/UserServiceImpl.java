package com.govy.base.service.impl;
import com.govy.base.mapper.Database;
import com.govy.model.Requests.*;
import java.time.Instant;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import static com.govy.common.BusinessException.require;
@Service public class UserServiceImpl {
 private final Database db;private final PasswordEncoder passwords;private final JwtEncoder encoder;
 public UserServiceImpl(Database db,PasswordEncoder passwords,JwtEncoder encoder){this.db=db;this.passwords=passwords;this.encoder=encoder;}
 public Map<String,Object> register(Register r){
  long id=db.insert("INSERT INTO users(username,password_hash,display_name,role) VALUES(#{username},#{password},#{name},'PARTICIPANT')","username",r.username().toLowerCase(Locale.ROOT),"password",passwords.encode(r.password()),"name",r.displayName());return profile(id);
 }
 public Map<String,Object> profile(long id){var u=db.one("SELECT id,username,display_name,role FROM users WHERE id=#{id} AND enabled=1","id",id);require(u!=null,401,"账号不可用");return u;}
 public Map<String,Object> login(Login r){
  var u=db.one("SELECT * FROM users WHERE username=#{username}","username",r.username().toLowerCase(Locale.ROOT));
  require(u!=null&&passwords.matches(r.password(),(String)u.get("password_hash"))&&((Number)u.get("enabled")).intValue()==1,401,"账号或密码不正确");
  var now=Instant.now();var claims=JwtClaimsSet.builder().issuer("poster-competition").subject(u.get("id").toString()).issuedAt(now).expiresAt(now.plusSeconds(7200)).build();
  String token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
  return Map.of("token",token,"user",profile(Database.id(u,"id")),"expiresIn",7200);
 }
}
