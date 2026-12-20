package com.govy.base.config;
import com.govy.base.mapper.Database;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwords(){return new BCryptPasswordEncoder();}
 @Bean SecretKeySpec jwtKey(@Value("${app.jwt-secret}") String key){
  if(key.length()<32)throw new IllegalArgumentException("APP_JWT_SECRET requires at least 32 characters");
  return new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"HmacSHA256");
 }
 @Bean JwtEncoder encoder(SecretKeySpec key){return new NimbusJwtEncoder(new ImmutableSecret<>(key));}
 @Bean JwtDecoder decoder(SecretKeySpec key){
  var d=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
  d.setJwtValidator(JwtValidators.createDefaultWithIssuer("poster-competition"));return d;
 }
 @Bean SecurityFilterChain security(HttpSecurity http,Database db)throws Exception {
  http.csrf(c->c.disable()).cors(c->{}).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
  http.authorizeHttpRequests(a->a.requestMatchers("/api/auth/**","/api/health").permitAll()
   .requestMatchers("/api/competitions/*/team","/api/competitions/*/team/**","/api/me/teams").hasRole("PARTICIPANT")
   .requestMatchers("/api/gallery/*/like").authenticated()
   .requestMatchers("/api/me/team-invitations/**").hasRole("PARTICIPANT")
   .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/competitions/**","/api/files/**","/api/gallery/**","/api/news/**","/api/public-announcements/**").permitAll()
   .requestMatchers("/api/admin/**").hasRole("ADMIN").requestMatchers("/api/judge/**").hasRole("JUDGE")
   .requestMatchers("/api/me/entries/**").hasRole("PARTICIPANT").anyRequest().authenticated());
  http.oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(jwt->{
   var u=db.one("SELECT u.id,u.role,u.enabled,COALESCE(p.credential_version,0) credential_version FROM users u LEFT JOIN user_profiles p ON p.user_id=u.id WHERE u.id=#{id}","id",jwt.getSubject());
   if(u==null||((Number)u.get("enabled")).intValue()!=1)throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
   Object version = jwt.getClaims().getOrDefault("credential_version", 0);
   if (!(version instanceof Number n) || n.longValue() != Database.id(u, "credential_version"))
    throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
   return new JwtAuthenticationToken(jwt,List.of(new SimpleGrantedAuthority("ROLE_"+u.get("role"))));
  })));return http.build();
 }
 @Bean CorsConfigurationSource cors(@Value("${app.cors-origins}") String origins){
  var c=new CorsConfiguration();c.setAllowedOriginPatterns(List.of(origins.split(",")));
  c.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
  c.setAllowedHeaders(List.of("Authorization","Content-Type"));
  var source=new UrlBasedCorsConfigurationSource();source.registerCorsConfiguration("/**",c);return source;
 }
}
