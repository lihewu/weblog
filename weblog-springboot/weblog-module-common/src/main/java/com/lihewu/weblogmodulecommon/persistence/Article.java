package com.lihewu.weblogmodulecommon.persistence;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName("article")
public class Article {
    public enum Status { DRAFT, PUBLISHED }

    @TableId(type = IdType.AUTO)
    private Long id;
    private String slug;
    private String title;
    private String summary;
    private String markdown;
    private String cover;
    private Status status;
    private Long authorId;
    private Long categoryId;
    // 仅迁移的历史公开文章使用，后续改 slug 仍能辨认来源。
    private String sourceKey;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime publishedAt;
    @TableField(exist = false)
    private Integer characterCount;
}
