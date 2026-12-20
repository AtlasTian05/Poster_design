package com.govy.base.controller;
import com.govy.base.service.impl.ManagementService;
import com.govy.model.Requests.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/api") @Validated
public class ManagementController {
 private final ManagementService management;
 public ManagementController(ManagementService management){this.management=management;}
 @GetMapping("/admin/users") public Object users(@RequestParam(defaultValue="") @Size(max=80) String q,@RequestParam(defaultValue="") @Pattern(regexp="|PARTICIPANT|JUDGE|ADMIN") String role,@RequestParam(defaultValue="1") @Min(1) @Max(10000) int page){return management.users(q,role,page);}
 @PostMapping("/admin/users") @ResponseStatus(HttpStatus.CREATED) public Object create(@RequestBody @Valid ManagedUser r){return Map.of("id",management.createUser(r));}
 @PutMapping("/admin/users/{uid}/enabled") public Object enabled(@PathVariable long uid,@RequestBody @Valid Enabled r){management.enabled(uid,r.enabled());return Map.of("message","账号状态已更新");}
 @GetMapping("/admin/teams") public Object teamDirectory(@RequestParam(defaultValue="") @Size(max=80) String q,
     @RequestParam(required=false) @Positive Long competitionId,
     @RequestParam(defaultValue="1") @Min(1) @Max(10000) int page){return management.teamDirectory(q,competitionId,page);}
 @GetMapping("/admin/competitions/{cid}/teams") public Object teams(@PathVariable long cid){return management.teams(cid);}
 @DeleteMapping("/admin/competitions/{cid}") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void deleteDraft(@PathVariable long cid){management.deleteDraft(cid);}
 @PutMapping("/admin/competitions/{cid}/works/{wid}/audit") public Object audit(@PathVariable long cid,@PathVariable long wid,@Valid @RequestBody Audit r){management.audit(cid,wid,r);return Map.of("message","审核已完成");}
 @PutMapping("/admin/competitions/{cid}/works/{wid}/award") public Object award(@PathVariable long cid,@PathVariable long wid,@Valid @RequestBody Award r){management.award(cid,wid,r.label());return Map.of("message","奖项已保存");}
 @PutMapping("/admin/competitions/{cid}/featured") public Object featured(@PathVariable long cid,@Valid @RequestBody Featured r){management.featured(cid,r.featured());return Map.of("message","精选设置已更新");}
 @GetMapping("/competitions/{cid}/announcements") public Object publicAnnouncements(@PathVariable long cid){return management.announcements(cid,false);}
 @GetMapping("/admin/announcements") public Object announcements(@RequestParam(required=false) Long competitionId){return management.announcements(competitionId,true);}
 @PostMapping("/admin/announcements") @ResponseStatus(HttpStatus.CREATED) public Object announcement(@Valid @RequestBody Announcement r){return Map.of("id",management.announcement(null,r));}
 @PutMapping("/admin/announcements/{id}") public Object updateAnnouncement(@PathVariable long id,@Valid @RequestBody Announcement r){return Map.of("id",management.announcement(id,r));}
 @DeleteMapping("/admin/announcements/{id}") public Object deleteAnnouncement(@PathVariable long id){management.deleteAnnouncement(id);return Map.of("message","公告已删除");}
}
