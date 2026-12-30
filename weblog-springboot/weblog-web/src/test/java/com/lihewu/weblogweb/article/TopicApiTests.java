package com.lihewu.weblogweb.article;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TopicApiTests extends ArticleIntegrationSupport {
    private static final String ROOT = "/admin/topics";
    private static final String CATEGORIES = ROOT + "/CATEGORY";
    private static final String TAGS = ROOT + "/TAG";

    private JsonNode topic(String list, String name) throws Exception {
        for (var row : data(admin(ROOT)).get(list)) {
            if (row.get("name").stringValue().equals(name)) return row;
        }
        throw new AssertionError("找不到新建的分类或标签");
    }

    private String newTag(String name) throws Exception {
        data(write(TAGS, Map.of("name", name)));
        return topic("tags", name).get("id").stringValue();
    }

    @Test
    void adminOnlyAndEnsuresUniqueNamesIncludingDisabledOnes() throws Exception {
        visitor(ROOT).andExpect(status().isUnauthorized());
        mvc.perform(post(TAGS).session(session)).andExpect(status().isForbidden());
        write(CATEGORIES, Map.of("name", "　")).andExpect(status().isBadRequest());
        write(TAGS, Map.of("name", "测".repeat(41))).andExpect(status().isBadRequest());
        write(ROOT + "/OTHER", Map.of("name", slug)).andExpect(status().isBadRequest());
        String id = newTag(slug);
        write(TAGS, Map.of("name", " " + slug.toUpperCase() + " ")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("13002"));
        String path = TAGS + "/" + id;
        data(write(path, Map.of("name", slug, "version", 1, "enabled", false)));
        write(TAGS, Map.of("name", slug)).andExpect(status().isConflict());
        write(path, Map.of("name", slug, "version", 1, "enabled", true)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("13004"));
        data(write(path, Map.of("name", slug, "version", 2, "enabled", true)));
        assertThat(topic("tags", slug).get("enabled").asBoolean()).isTrue();
        visitor("/articles/topics").andExpect(content().string(not(containsString(slug))));
    }

    @Test
    void publicationControlsTopicCountsAndCombinedSearchAndPreventsArchivingInUse() throws Exception {
        String category = "类" + slug;
        String tag = "签" + slug;
        data(write(CATEGORIES, Map.of("name", category)));
        String categoryId = topic("categories", category).get("id").stringValue();
        String tagId = newTag(tag);
        var body = form("article-" + slug);
        body.put("topics", Map.of("categoryId", categoryId, "tagIds", List.of(tagId)));
        var draft = data(write("/admin/articles", body));
        String path = "/admin/articles/" + draft.get("id").stringValue();
        assertThat(draft.at("/topics/categoryId").stringValue()).isEqualTo(categoryId);
        assertThat(topic("tags", tag).get("count").asInt()).isOne();
        visitor("/articles/topics").andExpect(content().string(not(containsString(slug))));
        write(CATEGORIES + "/" + categoryId, Map.of("name", category, "enabled", false, "version", 1))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("13003"));
        write(TAGS + "/" + tagId, Map.of("name", tag, "enabled", false, "version", 1))
                .andExpect(status().isConflict());
        data(write(path + "/publish", Map.of("version", 1)));
        mvc.perform(get("/articles").param("category", category).param("tag", tag))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].tags[0]").value(tag));
        visitor("/articles/topics").andExpect(content().string(containsString(tag)));
        var renamed = "改" + slug;
        data(write(TAGS + "/" + tagId, Map.of("name", renamed, "enabled", true, "version", 1)));
        mvc.perform(get("/articles").param("q", renamed)).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(get("/articles").param("tag", tag)).andExpect(jsonPath("$.data.total").value(0));
        data(write(path + "/withdraw", Map.of("version", 2)));
        visitor("/articles/topics").andExpect(content().string(not(containsString(slug))));
        assertThat(data(admin(path)).at("/topics/tagIds/0").stringValue()).isEqualTo(tagId);
    }

    @Test
    void preservesExistingLinksOnOldClientEditsAndChangesOrderOrClearsExplicitly() throws Exception {
        String a = newTag("A" + slug);
        String b = newTag("B" + slug);
        var body = form(slug);
        body.put("topics", Map.of("tagIds", List.of(b, a)));
        String path = "/admin/articles/" + data(write("/admin/articles", body)).get("id").stringValue();
        body.remove("topics");
        body.put("version", 1);
        assertThat(data(write(path, body)).at("/topics/tagIds/0").stringValue()).isEqualTo(b);
        body.put("version", 2);
        body.put("topics", Map.of("tagIds", List.of(a, b)));
        assertThat(data(write(path, body)).at("/topics/tagIds/0").stringValue()).isEqualTo(a);
        body.put("version", 3);
        body.put("topics", Map.of("tagIds", List.of()));
        assertThat(data(write(path, body)).at("/topics/tagIds").size()).isZero();
        assertThat(topic("tags", "A" + slug).get("count").asInt()).isZero();
        data(write(TAGS + "/" + a, Map.of("version", 1, "name", "A" + slug, "enabled", false)));
        body.put("version", 4);
        body.put("topics", Map.of("tagIds", List.of(b)));
        assertThat(data(write(path, body)).at("/topics/tagIds/0").stringValue()).isEqualTo(b);
    }

    @Test
    void rejectsBadLinksWithoutSavingTheBodyOrDroppingOldAssociations() throws Exception {
        String tag = newTag(slug);
        var form = form(slug);
        form.put("topics", Map.of("tagIds", List.of(tag)));
        String path = "/admin/articles/" + data(write("/admin/articles", form)).get("id").stringValue();
        form.put("title", "未被接纳的修改");
        form.put("version", 1);
        for (var invalid : List.of(Map.of("tagIds", List.of(tag, tag)),
                Map.of("tagIds", List.of(-1)), Map.of("tagIds", List.of(1,2,3,4,5,6,7,8,9,10,11)),
                Map.of("categoryId", Long.MAX_VALUE, "tagIds", List.of()),
                Map.of("tagIds", List.of(Long.MAX_VALUE)))) {
            form.put("topics", invalid);
            write(path, form).andExpect(status().isBadRequest());
        }
        var unchanged = data(admin(path));
        assertThat(unchanged.get("version").asInt()).isOne();
        assertThat(unchanged.at("/topics/tagIds/0").stringValue()).isEqualTo(tag);
        assertThat(unchanged.get("title").stringValue()).isEqualTo("文章 " + slug);
    }
}
