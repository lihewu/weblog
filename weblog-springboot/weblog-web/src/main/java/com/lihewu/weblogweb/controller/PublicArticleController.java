package com.lihewu.weblogweb.controller;

import com.lihewu.weblogmodulecommon.utils.PageResult;
import com.lihewu.weblogmodulecommon.utils.Response;
import com.lihewu.weblogweb.article.PublicArticles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/articles")
@Tag(name = "公开文章")
@RequiredArgsConstructor
public class PublicArticleController {
    private final PublicArticles articles;

    @GetMapping
    @Operation(summary = "分页检索已发布文章")
    public Response<PageResult<PublicArticles.Card>> list(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size, @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String category, @RequestParam(defaultValue = "") String tag) {
        return Response.success(articles.list(page, size, q, category, tag));
    }

    @GetMapping("/topics")
    @Operation(summary = "已发布文章的分类标签与篇数")
    public Response<PublicArticles.Topics> topics() {
        return Response.success(articles.topics());
    }

    @GetMapping("/latest")
    @Operation(summary = "最新发布")
    public Response<List<PublicArticles.Card>> latest(@RequestParam(defaultValue = "5") int limit) {
        return Response.success(articles.latest(limit));
    }

    @GetMapping("/archives")
    @Operation(summary = "按发布时间读取归档")
    public Response<PageResult<PublicArticles.Archive>> archives(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        return Response.success(articles.archives(page, size));
    }

    @GetMapping("/by-slug/{slug}")
    @Operation(summary = "按地址读取公开正文与相邻文章")
    public Response<PublicArticles.Detail> detail(@PathVariable String slug) {
        return Response.success(articles.read(slug));
    }
}
