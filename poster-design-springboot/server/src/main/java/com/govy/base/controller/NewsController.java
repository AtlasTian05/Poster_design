package com.govy.base.controller;

import com.govy.base.service.impl.NewsService;
import com.govy.model.Requests.NewsArticle;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@Validated
public class NewsController {
    private final NewsService news;

    public NewsController(NewsService news) {
        this.news = news;
    }

    @GetMapping("/news")
    public Map<String, Object> news(@RequestParam(defaultValue = "1") @Min(1) @Max(1000) int page) {
        return news.articles(page, false);
    }

    @GetMapping("/news/{id}")
    public Map<String, Object> news(@PathVariable long id) {
        return news.article(id, false);
    }

    @GetMapping("/public-announcements")
    public Map<String, Object> announcements(@RequestParam(defaultValue = "1") @Min(1) @Max(1000) int page) {
        return news.announcements(page);
    }

    @GetMapping("/public-announcements/{id}")
    public Map<String, Object> announcement(@PathVariable long id) {
        return news.announcement(id);
    }

    @GetMapping("/admin/news")
    public Map<String, Object> adminNews(@RequestParam(defaultValue = "1") @Min(1) @Max(1000) int page) {
        return news.articles(page, true);
    }

    @GetMapping("/admin/news/{id}")
    public Map<String, Object> adminNews(@PathVariable long id) {
        return news.article(id, true);
    }

    @PostMapping("/admin/news")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> create(@Valid @RequestBody NewsArticle input) {
        return Map.of("id", news.save(null, input));
    }

    @PutMapping("/admin/news/{id}")
    public Map<String, Long> update(@PathVariable long id, @Valid @RequestBody NewsArticle input) {
        return Map.of("id", news.save(id, input));
    }

    @DeleteMapping("/admin/news/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        news.remove(id);
    }
}
