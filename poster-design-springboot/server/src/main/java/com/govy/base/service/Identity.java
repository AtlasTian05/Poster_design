package com.govy.base.service;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import static com.govy.common.BusinessException.require;
@Component public class Identity {
 public Long optionalId(){Authentication a=SecurityContextHolder.getContext().getAuthentication();return a instanceof JwtAuthenticationToken?Long.valueOf(a.getName()):null;}
 public long id(){Long id=optionalId();require(id!=null,401,"请先登录");return id;}
 public String role(){Authentication a=SecurityContextHolder.getContext().getAuthentication();if(a==null)return "GUEST";return a.getAuthorities().stream().map(x->x.getAuthority().replace("ROLE_","")).findFirst().orElse("GUEST");}
 public void role(String role){require(role.equals(role()),403,"没有权限执行此操作");}
}
