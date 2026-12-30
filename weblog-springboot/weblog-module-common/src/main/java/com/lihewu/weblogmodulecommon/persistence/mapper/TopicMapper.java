package com.lihewu.weblogmodulecommon.persistence.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface TopicMapper {
    record Topic(String id, String name, int version, boolean enabled, long count) {}

    @Select("""
            SELECT CAST(c.id AS CHAR), c.name, c.version, c.enabled, COUNT(a.id)
            FROM category c LEFT JOIN article a ON a.category_id = c.id
            GROUP BY c.id ORDER BY c.enabled DESC, c.id
            """)
    List<Topic> categories();

    @Select("""
            SELECT CAST(t.id AS CHAR), t.name, t.version, t.enabled, COUNT(atg.article_id)
            FROM tag t LEFT JOIN article_tag atg ON atg.tag_id = t.id AND atg.active
            GROUP BY t.id ORDER BY t.enabled DESC, t.id
            """)
    List<Topic> tags();

    @Select("SELECT enabled FROM category WHERE id = #{id} FOR UPDATE")
    Boolean lockCategory(long id);

    @Select("SELECT enabled FROM tag WHERE id = #{id} FOR UPDATE")
    Boolean lockTag(long id);

    @Select("SELECT id FROM article WHERE category_id = #{id} LIMIT 1 FOR UPDATE")
    Long categoryReference(long id);

    @Select("SELECT article_id FROM article_tag WHERE tag_id = #{id} AND active LIMIT 1 FOR UPDATE")
    Long tagReference(long id);

    @Insert("INSERT INTO category(name) VALUES (#{name})")
    void createCategory(String name);

    @Insert("INSERT INTO tag(name) VALUES (#{name})")
    void createTag(String name);

    @Update("""
            UPDATE category SET name = #{name}, enabled = #{enabled}, version = version + 1
            WHERE id = #{id} AND version = #{version}
            """)
    int editCategory(@Param("id") long id, @Param("name") String name,
                     @Param("version") int version, @Param("enabled") boolean enabled);

    @Update("""
            UPDATE tag SET name = #{name}, enabled = #{enabled}, version = version + 1
            WHERE id = #{id} AND version = #{version}
            """)
    int editTag(@Param("id") long id, @Param("name") String name,
                @Param("version") int version, @Param("enabled") boolean enabled);

    @Select("SELECT CAST(tag_id AS CHAR) FROM article_tag WHERE article_id = #{id} AND active ORDER BY sort_order")
    List<String> tagIds(long id);

    @Update("UPDATE article_tag SET active = FALSE WHERE article_id = #{id} AND active")
    void detachTags(long id);

    @Insert("""
            INSERT INTO article_tag(article_id, tag_id, sort_order, active) VALUES (#{article}, #{tag}, #{position}, TRUE)
            ON DUPLICATE KEY UPDATE sort_order = #{position}, active = TRUE
            """)
    void attachTag(@Param("article") long article, @Param("tag") long tag, @Param("position") int position);
}
