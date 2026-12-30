package com.lihewu.weblogmoduleadmin.article;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record ArticleForm(
        @NotBlank(message = "请输入标题") @Size(max = 160, message = "标题不能超过 160 个字符") String title,
        @NotBlank(message = "请填写文章地址")
        @Pattern(regexp = "(?=.{1,120}$)[a-z0-9]+(-[a-z0-9]+)*", message = "文章地址使用小写字母、数字及单横线，最长 120 位") String slug,
        @Size(max = 400, message = "摘要不能超过 400 个字符") String summary,
        @NotNull(message = "请提供正文") @Size(max = 200000, message = "正文不能超过 20 万个字符") String markdown,
        @Pattern(regexp = "desk|train|cabin", message = "未知封面") String cover,
        @Positive(message = "版本号无效") Integer version,
        @Valid TopicService.Selection topics) {
}
