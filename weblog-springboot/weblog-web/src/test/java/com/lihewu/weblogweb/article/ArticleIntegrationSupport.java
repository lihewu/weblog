package com.lihewu.weblogweb.article;

import com.lihewu.weblogmodulecommon.persistence.AdminUser;
import com.lihewu.weblogmodulecommon.persistence.mapper.AdminUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("test")
@Transactional
abstract class ArticleIntegrationSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AdminUserMapper users;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;

    final MockHttpSession session = new MockHttpSession();
    final String slug = UUID.randomUUID().toString();
    String csrf;

    @BeforeEach
    void loginWithIsolatedAccount() throws Exception {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("weblog_test");
        assertThat(jdbc.queryForObject("SELECT CURRENT_USER()", String.class)).isEqualTo("weblog_test@127.0.0.1");
        AdminUser user = new AdminUser();
        String password = UUID.randomUUID().toString();
        user.setNickname("编辑验收");
        user.setUsername(UUID.randomUUID().toString());
        user.setPasswordHash(encoder.encode(password));
        users.insert(user);
        csrf = data(admin("/admin/csrf")).get("token").stringValue();
        data(write("/admin/login", Map.of("username", user.getUsername(), "password", password)));
        csrf = data(admin("/admin/csrf")).get("token").stringValue();
    }

    ResultActions admin(String path) throws Exception {
        return mvc.perform(get(path).session(session));
    }

    ResultActions visitor(String path) throws Exception {
        return mvc.perform(get(path));
    }

    ResultActions write(String path, Object body) throws Exception {
        return mvc.perform(post(path).session(session).header("X-CSRF-TOKEN", csrf)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    JsonNode data(ResultActions result) throws Exception {
        byte[] body = result.andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        JsonNode root = json.readTree(body);
        assertThat(root.get("success").asBoolean()).isTrue();
        return root.get("data");
    }

    Map<String, Object> form(String key) {
        return new HashMap<>(Map.of("title", "文章 " + key, "slug", key,
                "markdown", "## 章节\n\n春天 🍵 Hello", "summary", "摘要", "cover", "train"));
    }

    String create(String key) throws Exception {
        return "/admin/articles/" + data(write("/admin/articles", form(key))).get("id").stringValue();
    }
}
