package com.govy.base.controller;
import com.govy.base.service.impl.DiscoveryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api") @Validated
public class DiscoveryController {
 private final DiscoveryService discovery;
 public DiscoveryController(DiscoveryService discovery){this.discovery=discovery;}
 public record ReadMessages(@NotNull @Size(max=100) List<@NotNull @Pattern(regexp="[a-zA-Z0-9:_-]{1,120}") String> keys){}
 @GetMapping("/gallery") public Object gallery(@RequestParam(defaultValue="") @Size(max=80) String q,@RequestParam(defaultValue="") @Size(max=20) String category,@RequestParam(defaultValue="false") boolean awarded,@RequestParam(defaultValue="1") @Min(1) @Max(1000) int page){return discovery.gallery(q,category,awarded,page);}
 @GetMapping("/gallery/{id}") public Object work(@PathVariable long id){return discovery.galleryWork(id);}
 @PutMapping("/gallery/{id}/like") public Object like(@PathVariable long id){return discovery.like(id,true);}
 @DeleteMapping("/gallery/{id}/like") public Object unlike(@PathVariable long id){return discovery.like(id,false);}
 @GetMapping("/me/favorites") public Object favorites(@RequestParam(defaultValue="1") @Min(1) @Max(1000) int page){return discovery.favorites(page);}
 @GetMapping("/me/favorites/{cid}") public Object saved(@PathVariable long cid){return Map.of("saved",discovery.saved(cid));}
 @PutMapping("/me/favorites/{cid}") public Object save(@PathVariable long cid){discovery.favorite(cid,true);return Map.of("saved",true);}
 @DeleteMapping("/me/favorites/{cid}") public Object remove(@PathVariable long cid){discovery.favorite(cid,false);return Map.of("saved",false);}
 @GetMapping("/me/notifications") public Object notifications(){return discovery.notifications();}
 @PutMapping("/me/notifications/read") public Object read(@RequestBody @Valid ReadMessages r){discovery.markRead(r.keys());return Map.of("message","已标记为已读");}
}
