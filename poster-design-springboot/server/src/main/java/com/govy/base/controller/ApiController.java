package com.govy.base.controller;
import com.govy.base.service.*;import com.govy.base.service.impl.*;import com.govy.model.Requests.*;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;import org.springframework.validation.annotation.Validated;
import org.springframework.http.*;import org.springframework.web.bind.annotation.*;import org.springframework.web.multipart.MultipartFile;
import java.util.*;import java.io.IOException;
@RestController @RequestMapping("/api") @Validated
public class ApiController {
 private final Identity identity;private final UserServiceImpl users;private final CompetitionServiceImpl competitions;private final WorkServiceImpl works;private final JudgeServiceImpl judges;private final ResultService results;private final FileStorageService files;
 public ApiController(Identity identity,UserServiceImpl users,CompetitionServiceImpl competitions,WorkServiceImpl works,JudgeServiceImpl judges,ResultService results,FileStorageService files){this.identity=identity;this.users=users;this.competitions=competitions;this.works=works;this.judges=judges;this.results=results;this.files=files;}
 @GetMapping("/health") public Object health(){return Map.of("status","UP");}
 @PostMapping("/auth/login") public Object login(@RequestBody @Valid Login r){return users.login(r);}
 @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED) public Object register(@RequestBody @Valid Register r){return users.register(r);}
 @GetMapping("/me") public Object me(){return users.profile(identity.id());}
 @GetMapping("/competitions") public Object list(@RequestParam(defaultValue="") @Size(max=80) String q,@RequestParam(defaultValue="") @Size(max=20) String category,@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="1") @Min(1) @Max(1000) int page){return Map.of("items",competitions.list(q,category,status,page),"page",page,"pageSize",24);}
 @GetMapping("/competitions/{id}") public Object detail(@PathVariable long id){return competitions.detail(id);}
 @PostMapping("/competitions/{id}/entries") @ResponseStatus(HttpStatus.CREATED) public Object enter(@PathVariable long id,@RequestBody @Valid Work r){return Map.of("workId",works.saveWorkAndEnlist(id,r));}
 @GetMapping("/me/entries") public Object mine(){return works.mine();}
 @PutMapping("/me/entries/{id}/work") public Object update(@PathVariable long id,@RequestBody @Valid Work r){works.update(id,r);return Map.of("message","作品已更新");}
 @GetMapping("/competitions/{id}/results") public Object results(@PathVariable long id){return results.published(id);}
 @PostMapping("/files") @ResponseStatus(HttpStatus.CREATED) public Object upload(@RequestParam MultipartFile file,@RequestParam(defaultValue="WORK") String purpose)throws IOException{return Map.of("id",files.upload(file,purpose));}
 @GetMapping("/files/{id}") public ResponseEntity<byte[]> file(@PathVariable long id)throws IOException{return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore()).body(files.read(id));}
 @GetMapping("/judge/assignments") public Object assignments(){return judges.assignments();}
 @PutMapping("/judge/assignments/{id}/review") public Object score(@PathVariable long id,@RequestBody @Valid Score r){judges.uploadScoreAndComment(id,r);return Map.of("message","评分已保存");}
 @GetMapping("/admin/competitions") public Object admin(){return competitions.admin();}
 @PostMapping("/admin/competitions") @ResponseStatus(HttpStatus.CREATED) public Object create(@RequestBody @Valid Competition r){return Map.of("id",competitions.save(null,r));}
 @PutMapping("/admin/competitions/{id}") public Object edit(@PathVariable long id,@RequestBody @Valid Competition r){return Map.of("id",competitions.save(id,r));}
 @PostMapping("/admin/competitions/{id}/open") public Object open(@PathVariable long id){competitions.phase(id,"OPEN");return Map.of("message","已开放投稿");}
 @PostMapping("/admin/competitions/{id}/start-judging") public Object start(@PathVariable long id){competitions.phase(id,"JUDGING");return Map.of("message","已进入评审");}
 @GetMapping("/admin/competitions/{id}/works") public Object works(@PathVariable long id){return competitions.works(id);}
 @GetMapping("/admin/judges") public Object judges(){return competitions.judges();}
 @PutMapping("/admin/competitions/{cid}/works/{wid}/assignments") public Object assign(@PathVariable long cid,@PathVariable long wid,@RequestBody @Valid Assign r){competitions.assign(cid,wid,r);return Map.of("message","评委已分配");}
 @GetMapping("/admin/competitions/{id}/result-preview") public Object preview(@PathVariable long id){return results.preview(id);}
 @PostMapping("/admin/competitions/{id}/publish") public Object publish(@PathVariable long id){results.publish(id);return Map.of("message","结果已发布");}
 @PostMapping("/admin/competitions/{id}/apply-award-rules") public Object awards(@PathVariable long id){return Map.of("updated",results.applyAwardRules(id));}
}
