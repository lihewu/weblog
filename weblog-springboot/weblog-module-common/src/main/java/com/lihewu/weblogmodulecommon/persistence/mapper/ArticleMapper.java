package com.lihewu.weblogmodulecommon.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lihewu.weblogmodulecommon.persistence.Article;
import org.apache.ibatis.annotations.Update;

public interface ArticleMapper extends BaseMapper<Article> {
    // 版本比较与写入在同一条 SQL 内完成。明确写入 NULL 才能清空下架时间。
    @Update("""
            UPDATE article
            SET title = #{title}, slug = #{slug}, summary = #{summary},
                markdown = #{markdown}, cover = #{cover}, status = #{status},
                published_at = #{publishedAt}, version = version + 1
            WHERE id = #{id} AND version = #{version}
            """)
    int updateVersioned(Article article);
}
