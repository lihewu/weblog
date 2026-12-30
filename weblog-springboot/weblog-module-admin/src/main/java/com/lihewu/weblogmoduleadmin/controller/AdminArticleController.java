package com.lihewu.weblogmoduleadmin.controller;

import com.lihewu.weblogmoduleadmin.article.ArticleForm;
import com.lihewu.weblogmoduleadmin.article.ArticleService;
import com.lihewu.weblogmoduleadmin.auth.AdminPrincipal;
import com.lihewu.weblogmodulecommon.aspect.ApiOperationLog;
import com.lihewu.weblogmodulecommon.persistence.Article;
import com.lihewu.weblogmodulecommon.utils.PageResult;
import com.lihewu.weblogmodulecommon.utils.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/articles")
@Tag(name = "文章管理")
@RequiredArgsConstructor
public class AdminArticleController {
    private final ArticleService service;

    public record Change(@NotNull(message = "缺少版本号") @Positive(message = "版本号无效") Integer version) {}

    @GetMapping
    @Operation(summary = "分页查询后台文章")
    public Response<PageResult<ArticleService.Row>> list(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size, @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Article.Status status) {
        return Response.success(service.list(page, size, q, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "打开文章编辑内容")
    public Response<ArticleService.Detail> detail(@PathVariable long id) {
        return Response.success(service.get(id));
    }

    @PostMapping
    @Operation(summary = "新建文章草稿")
    @ApiOperationLog(description = "创建文章草稿")
    public Response<ArticleService.Detail> create(@Validated @RequestBody ArticleForm form,
            @Parameter(hidden = true) @AuthenticationPrincipal AdminPrincipal user) {
        return Response.success(service.create(user.id(), form));
    }

    @PostMapping("/{id}")
    @Operation(summary = "按版本编辑，保持原发布状态")
    @ApiOperationLog(description = "保存文章")
    public Response<ArticleService.Detail> edit(@PathVariable long id, @Validated @RequestBody ArticleForm form) {
        return Response.success(service.edit(id, form));
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "发布当前草稿")
    @ApiOperationLog(description = "发布文章")
    public Response<ArticleService.Detail> publish(@PathVariable long id, @Validated @RequestBody Change change) {
        return Response.success(service.publish(id, change.version()));
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "下架并保留草稿")
    @ApiOperationLog(description = "下架文章")
    public Response<ArticleService.Detail> withdraw(@PathVariable long id, @Validated @RequestBody Change change) {
        return Response.success(service.withdraw(id, change.version()));
    }
}
