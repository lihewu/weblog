package com.lihewu.weblogmoduleadmin.controller;

import com.lihewu.weblogmoduleadmin.article.TopicService;
import com.lihewu.weblogmoduleadmin.article.TopicService.Kind;
import com.lihewu.weblogmodulecommon.aspect.ApiOperationLog;
import com.lihewu.weblogmodulecommon.utils.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/topics")
@Tag(name = "分类与标签")
@RequiredArgsConstructor
public class TopicController {
    private final TopicService service;

    public record Create(@NotBlank(message = "请输入名称") @Size(max = 40, message = "名称最多 40 个字符") String name) {}
    public record Edit(@NotBlank(message = "请输入名称") @Size(max = 40, message = "名称最多 40 个字符") String name,
                       @NotNull(message = "缺少版本号") @Positive(message = "版本号无效") Integer version,
                       @NotNull(message = "缺少启用状态") Boolean enabled) {}

    @GetMapping
    @Operation(summary = "全部分类标签与关联文章数")
    public Response<TopicService.Catalog> catalog() {
        return Response.success(service.catalog());
    }

    @PostMapping("/{kind}")
    @Operation(summary = "新增分类或标签")
    @ApiOperationLog(description = "新增分类或标签")
    public Response<Void> create(@PathVariable Kind kind, @RequestBody @Validated Create form) {
        service.create(kind, form.name());
        return Response.success();
    }

    @PostMapping("/{kind}/{id}")
    @Operation(summary = "重命名、停用或恢复分类标签")
    @ApiOperationLog(description = "更新分类或标签")
    public Response<Void> update(@PathVariable Kind kind, @PathVariable long id, @RequestBody @Validated Edit form) {
        service.update(kind, id, form.name(), form.version(), form.enabled());
        return Response.success();
    }
}
