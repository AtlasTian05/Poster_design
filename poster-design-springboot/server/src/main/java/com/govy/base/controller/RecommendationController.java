package com.govy.base.controller;
import com.govy.base.service.impl.RecommendationService;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/competitions")
public class RecommendationController {
 private final RecommendationService service;
 public RecommendationController(RecommendationService service){this.service=service;}
 @GetMapping("/recommendations") public Object recommend(){return service.recommend();}
}
