package com.lihewu.weblogmodulecommon.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lihewu.weblogmodulecommon.persistence.Article;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface ArticleMapper extends BaseMapper<Article> {
    List<Article> adminPage(@Param("title") String title, @Param("status") Article.Status status,
                            @Param("offset") long offset, @Param("size") int size);
    long adminCount(@Param("title") String title, @Param("status") Article.Status status);

    List<Article> publicPage(@Param("terms") List<String> terms, @Param("offset") long offset,
                             @Param("size") int size);
    long publicCount(@Param("terms") List<String> terms);
    Article adjacent(@Param("date") LocalDateTime date, @Param("id") long id, @Param("newer") boolean newer);

    // 版本比较与写入在同一条 SQL 内完成。下架时需要明确清空发布时间。
    @Update("""
            UPDATE article
            SET title = #{title}, slug = #{slug}, summary = #{summary},
                markdown = #{markdown}, cover = #{cover}, status = #{status},
                published_at = #{publishedAt}, version = version + 1
            WHERE id = #{id} AND version = #{version}
            """)
    int updateVersioned(Article article);
}
