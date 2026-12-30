package com.lihewu.weblogweb.auth;

import com.lihewu.weblogmoduleadmin.auth.AdminPasswordService;
import com.lihewu.weblogmodulecommon.persistence.AdminUser;
import com.lihewu.weblogmodulecommon.persistence.mapper.AdminUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("test")
@Transactional
class SessionTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AdminUserMapper users;
    @Autowired AdminPasswordService passwords;
    @Autowired PasswordEncoder encoder;

    private final String username = UUID.randomUUID().toString();
    private final String password = UUID.randomUUID().toString();
    private final MockHttpSession session = new MockHttpSession();

    @BeforeEach
    void testDatabaseOnly() {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("weblog_test");
    }

    private AdminUser fixture(boolean enabled) {
        AdminUser user = new AdminUser();
        user.setUsername(username);
        user.setPasswordHash(encoder.encode(password));
        user.setNickname("会话测试");
        user.setEnabled(enabled);
        users.insert(user);
        return user;
    }

    private String token() throws Exception {
        var result = mvc.perform(get("/admin/csrf").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.headerName").value("X-CSRF-TOKEN"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andReturn();
        return json.readTree(result.getResponse().getContentAsByteArray()).at("/data/token").stringValue();
    }

    private MockHttpServletRequestBuilder login(String raw, String csrf) {
        return post("/admin/login").session(session).with(req -> {
            req.setRequestedSessionId(session.getId());
            req.setRemoteAddr("192.0.2.11");
            return req;
        }).header("X-CSRF-TOKEN", csrf).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", username, "password", raw)));
    }

    @Test
    void blocksAnonymousAndRejectsMissingOrInvalidCsrfBeforeCredentials() throws Exception {
        mvc.perform(get("/admin/user/info")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("11001"));
        mvc.perform(get("/admin/private")).andExpect(status().isUnauthorized());
        mvc.perform(post("/admin/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("11004"));
        mvc.perform(post("/admin/login").with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.success").value(false));
        mvc.perform(post("/admin/logout").session(session).header("X-CSRF-TOKEN", token()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validatesJsonWithoutEchoingSensitiveInput() throws Exception {
        String csrf = token();
        mvc.perform(login(" ", csrf)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("10001"))
                .andExpect(content().string(not(containsString(username))));
        mvc.perform(post("/admin/login").session(session).header("X-CSRF-TOKEN", csrf)
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("10002"));
    }

    @Test
    void rotatesSessionAndCsrfRestoresAndLogsOut() throws Exception {
        AdminUser user = fixture(true);
        String before = token();
        String oldId = session.getId();
        mvc.perform(login(password, before)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.data.username").value(username))
                .andExpect(jsonPath("$.data.nickname").value("会话测试"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.sessionVersion").doesNotHaveJsonPath());
        assertThat(session.getId().equals(oldId)).isFalse();
        mvc.perform(get("/admin/user/info").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(username));
        mvc.perform(post("/admin/logout").session(session).header("X-CSRF-TOKEN", before))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/logout").session(session).header("X-CSRF-TOKEN", token()))
                .andExpect(status().isOk()).andExpect(cookie().maxAge("WEBLOGSESSION", 0));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/admin/user/info")).andExpect(status().isUnauthorized());
    }

    @Test
    void indistinguishableFailuresIncludeDisabledAndUnknownUsers() throws Exception {
        String csrf = token();
        mvc.perform(login(password, csrf)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("11002"));
        fixture(false);
        mvc.perform(login(password, csrf)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
        mvc.perform(get("/admin/user/info").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void passwordResetRevokesSessionAndDoesNotStorePlaintext() throws Exception {
        AdminUser user = fixture(true);
        mvc.perform(login(password, token())).andExpect(status().isOk());
        String replacement = UUID.randomUUID().toString();
        passwords.reset(username, replacement.toCharArray());
        var updated = users.selectById(user.getId());
        assertThat(updated.getSessionVersion()).isOne();
        assertThat(encoder.matches(replacement, updated.getPasswordHash())).isTrue();
        assertThat(encoder.matches(password, updated.getPasswordHash())).isFalse();
        mvc.perform(get("/admin/user/info").session(session)).andExpect(status().isUnauthorized());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void disablingAccountRejectsAnExistingSession() throws Exception {
        AdminUser user = fixture(true);
        mvc.perform(login(password, token())).andExpect(status().isOk());
        user.setEnabled(false);
        users.updateById(user);
        mvc.perform(get("/admin/user/info").session(session)).andExpect(status().isUnauthorized());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void initializationCannotReplaceExistingAccount() {
        fixture(true);
        assertThatThrownBy(() -> passwords.initialize("another", "重复初始化", password.toCharArray()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void avoidsBcryptTruncationAndShortPasswords() {
        assertThatThrownBy(() -> passwords.reset(username, "短".repeat(25).toCharArray()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> passwords.reset(username, "少".repeat(11).toCharArray()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void throttlesFifthFailureAndRejectsFurtherGuessesAcrossUsernames() throws Exception {
        String csrf = token();
        for (int i = 0; i < 5; i++) {
            mvc.perform(login(password, csrf).with(req -> { req.setRemoteAddr("192.0.2.88"); return req; }))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(login(password, csrf)).andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("11005"));
        mvc.perform(login(password, csrf).with(req -> {
            req.setRemoteAddr("192.0.2.88");
            req.setContent(json.writeValueAsBytes(Map.of("username", UUID.randomUUID().toString(), "password", password)));
            return req;
        })).andExpect(status().isTooManyRequests());
    }
}
