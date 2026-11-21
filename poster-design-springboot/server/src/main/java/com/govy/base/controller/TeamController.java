package com.govy.base.controller;
import com.govy.base.service.impl.TeamService;
import com.govy.model.Requests.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.Map;
@RestController @RequestMapping("/api")
public class TeamController {
 private final TeamService teams;
 public TeamController(TeamService teams){this.teams=teams;}
 @GetMapping("/me/teams") public Object mine(){return teams.mine();}
 @GetMapping("/competitions/{cid}/team") public Object current(@PathVariable long cid){return teams.current(cid);}
 @PostMapping("/competitions/{cid}/team") @ResponseStatus(HttpStatus.CREATED) public Object create(@PathVariable long cid,@Valid @RequestBody TeamName r){return teams.create(cid,r);}
 @PostMapping("/competitions/{cid}/team/join") public Object join(@PathVariable long cid,@Valid @RequestBody TeamJoin r){return teams.join(cid,r.code());}
 @PutMapping("/competitions/{cid}/team") public Object rename(@PathVariable long cid,@Valid @RequestBody TeamName r){teams.rename(cid,r);return Map.of("message","队伍名称已更新");}
 @PostMapping("/competitions/{cid}/team/invite-code") public Object renew(@PathVariable long cid){teams.renew(cid);return Map.of("message","邀请码已更新");}
 @DeleteMapping("/competitions/{cid}/team/members/{uid}") public Object remove(@PathVariable long cid,@PathVariable long uid){teams.remove(cid,uid);return Map.of("message","成员已移除");}
 @PostMapping("/competitions/{cid}/team/leave") public Object leave(@PathVariable long cid){teams.leave(cid);return Map.of("message","已退出队伍");}
 @DeleteMapping("/competitions/{cid}/team") public Object disband(@PathVariable long cid){teams.disband(cid);return Map.of("message","队伍已解散");}
}
