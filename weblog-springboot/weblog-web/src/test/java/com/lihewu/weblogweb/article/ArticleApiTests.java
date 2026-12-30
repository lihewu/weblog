package com.lihewu.weblogweb.article;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ArticleApiTests extends ArticleIntegrationSupport {
    @Test
    void authenticatesReadsAndRequiresCsrfForEveryMutation() throws Exception {
        visitor("/admin/articles").andExpect(status().isUnauthorized());
        visitor("/admin/articles/1").andExpect(status().isUnauthorized());
        for (String path : List.of("/admin/articles", "/admin/articles/1", "/admin/articles/1/publish",
                "/admin/articles/1/withdraw")) {
            mvc.perform(post(path).session(session).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("11004"));
        }
        mvc.perform(delete("/admin/articles/1").session(session).header("X-CSRF-TOKEN", csrf))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void keepsDraftsOutOfEveryPublicProjectionAndWithdrawsSameUrl() throws Exception {
        long before = data(visitor("/articles")).get("total").asLong();
        String path = create(slug);
        String publicPath = "/articles/by-slug/" + slug;
        admin(path).andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.markdown").value(form(slug).get("markdown")))
                .andExpect(jsonPath("$.data.version").value(1));
        admin("/admin/articles?q=" + slug + "&status=DRAFT")
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].markdown").doesNotHaveJsonPath());
        hidden(before);
        var body = form(slug);
        body.put("version", 1);
        body.put("title", "保存过的文章 " + slug);
        data(write(path, body));
        var published = data(write(path + "/publish", Map.of("version", 2)));
        assertThat(published.get("status").stringValue()).isEqualTo("PUBLISHED");
        String time = published.get("publishedAt").stringValue();
        assertThat(time).isNotBlank();
        visitor(publicPath).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.article.title").value(body.get("title")))
                .andExpect(jsonPath("$.data.article.version").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.article.authorId").doesNotHaveJsonPath());
        mvc.perform(get("/articles").param("q", slug + " ＨＥＬＬＯ 春天"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].markdown").doesNotHaveJsonPath());
        visitor("/articles/archives?size=100").andExpect(jsonPath("$.data.total").value(before + 1));
        body.put("markdown", "新内容");
        body.put("version", 3);
        write(path, body).andExpect(status().isOk()).andExpect(jsonPath("$.data.publishedAt").value(time));
        visitor(publicPath).andExpect(jsonPath("$.data.markdown").value("新内容"));
        var withdrawn = data(write(path + "/withdraw", Map.of("version", 4)));
        assertThat(withdrawn.get("publishedAt").isNull()).isTrue();
        hidden(before);
        admin(path).andExpect(jsonPath("$.data.markdown").value("新内容"));
    }

    private void hidden(long total) throws Exception {
        visitor("/articles/by-slug/" + slug).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("12001"));
        visitor("/articles?q=" + slug).andExpect(jsonPath("$.data.total").value(0));
        visitor("/articles?size=100").andExpect(jsonPath("$.data.total").value(total))
                .andExpect(content().string(not(containsString(slug))));
        visitor("/articles/archives?size=100").andExpect(jsonPath("$.data.total").value(total))
                .andExpect(content().string(not(containsString(slug))));
        visitor("/articles/latest?limit=20").andExpect(content().string(not(containsString(slug))));
    }

    @Test
    void uniqueSlugsAndVersionChecksAreEnforcedEvenForPublishedChanges() throws Exception {
        String path = create(slug);
        write("/admin/articles", form(slug)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("12002"));
        String other = create(slug + "-other");
        var clash = form(slug);
        clash.put("version", 1);
        write(other, clash).andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("12002"));
        write(path + "/withdraw", Map.of("version", 1)).andExpect(status().isConflict());
        data(write(path + "/publish", Map.of("version", 1)));
        write(path + "/publish", Map.of("version", 2)).andExpect(status().isConflict());
        write(path, clash).andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("12003"));
        write(path + "/withdraw", Map.of("version", 1)).andExpect(status().isConflict());
        clash.put("version", 2);
        clash.put("markdown", "  ");
        write(path, clash).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("12005"));
        visitor("/articles/by-slug/" + slug).andExpect(status().isOk());
    }

    @Test
    void stablePaginationAndAdjacencySkipDraftsAtEqualTimestamps() throws Exception {
        for (String suffix : List.of("-one", "-two", "-three", "-four")) {
            String path = create(slug + suffix);
            if (!suffix.equals("-two")) data(write(path + "/publish", Map.of("version", 1)));
        }
        jdbc.update("UPDATE article SET published_at='2098-01-01 00:00:00' WHERE status='PUBLISHED' AND slug LIKE ?", slug + "%");
        visitor("/articles/by-slug/" + slug + "-three")
                .andExpect(jsonPath("$.data.newer.slug").value(slug + "-four"))
                .andExpect(jsonPath("$.data.older.slug").value(slug + "-one"))
                .andExpect(content().string(not(containsString(slug + "-two"))));
        visitor("/articles?size=1&page=2&q=" + slug)
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.items[0].slug").value(slug + "-three"));
        visitor("/articles/latest?limit=1").andExpect(jsonPath("$.data[0].slug").value(slug + "-four"));
        admin("/admin/articles?q=" + slug + "&status=PUBLISHED&size=1")
                .andExpect(jsonPath("$.data.total").value(3)).andExpect(jsonPath("$.data.items.length()").value(1));
        visitor("/articles?size=1&page=4&q=" + slug).andExpect(jsonPath("$.data.items").isEmpty());
    }

    @Test
    void validatesFieldsAndAcceptsDraftsWithEmptyBodyButCannotPublishThem() throws Exception {
        for (var invalid : Map.of("title", " ", "slug", "bad--slug", "summary", "文".repeat(401),
                "cover", "missing", "markdown", "文".repeat(200001)).entrySet()) {
            var body = form(slug);
            body.put(invalid.getKey(), invalid.getValue());
            write("/admin/articles", body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value("10001"));
        }
        var blank = form(slug);
        blank.put("title", "文".repeat(160));
        blank.put("slug", "a".repeat(120));
        blank.put("summary", "摘".repeat(400));
        blank.put("markdown", "");
        String id = data(write("/admin/articles", blank)).get("id").stringValue();
        String path = "/admin/articles/" + id;
        write(path + "/publish", Map.of("version", 1)).andExpect(status().isBadRequest());
        write(path, blank).andExpect(status().isBadRequest());
        write(path + "/withdraw", Map.of()).andExpect(status().isBadRequest());
        blank.put("version", 1);
        blank.put("markdown", "文".repeat(200000));
        data(write(path, blank));
    }

    @Test
    void retainsMigratedPublicLinksAndCombinesTopicsAndSearch() throws Exception {
        visitor("/articles/by-slug/waiting-for-session")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.article.title").value("刷新页面时，路由守卫在等什么？"))
                .andExpect(jsonPath("$.data.article.tags[1]").value("Pinia"))
                .andExpect(jsonPath("$.data.article.category").value("前端开发"))
                .andExpect(jsonPath("$.data.markdown").value(containsString("Promise<void>")));
        mvc.perform(get("/articles").param("category", "前端开发").param("tag", "Vue 3")
                        .param("q", "ＰＩＮＩＡ 会话"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].slug").value("waiting-for-session"));
        mvc.perform(get("/articles").param("category", "前端开发").param("tag", slug))
                .andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get("/articles").param("category", "x".repeat(41))).andExpect(status().isBadRequest());
        visitor("/articles/topics").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categories[*].name").value(org.hamcrest.Matchers.hasItem("前端开发")))
                .andExpect(jsonPath("$.data.tags[*].name").value(org.hamcrest.Matchers.hasItem("CSS")));
    }

    @Test
    void rejectsInvalidPagesAndTreatsWildcardCharactersLiterally() throws Exception {
        for (String query : List.of("?size=0", "?size=101", "?page=0", "?page=abc", "?q=" + "x".repeat(161))) {
            visitor("/articles" + query).andExpect(status().isBadRequest());
            admin("/admin/articles" + query).andExpect(status().isBadRequest());
        }
        visitor("/articles/latest?limit=21").andExpect(status().isBadRequest());
        admin("/admin/articles?status=unknown").andExpect(status().isBadRequest());
        admin("/admin/articles/0").andExpect(status().isBadRequest());
        admin("/admin/articles/9223372036854775807").andExpect(status().isNotFound());
        String path = create(slug);
        data(write(path + "/publish", Map.of("version", 1)));
        mvc.perform(get("/articles").param("q", slug + "_%"))
                .andExpect(jsonPath("$.data.total").value(0));
    }
}
