package com.lihewu.weblogweb.persistence;

import com.lihewu.weblogmodulecommon.persistence.AdminAccounts;
import com.lihewu.weblogmodulecommon.persistence.AdminUser;
import com.lihewu.weblogmodulecommon.persistence.Article;
import com.lihewu.weblogmodulecommon.persistence.ArticleStore;
import com.lihewu.weblogmodulecommon.persistence.mapper.AdminUserMapper;
import com.lihewu.weblogmodulecommon.persistence.mapper.ArticleMapper;
import com.lihewu.weblogmodulecommon.utils.JsonUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PersistenceTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired AdminUserMapper users;
    @Autowired AdminAccounts accounts;
    @Autowired ArticleMapper articles;
    @Autowired ArticleStore store;
    @Autowired TransactionTemplate transactions;

    @BeforeEach
    void verifyIsolationBeforeWrites() {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("weblog_test");
        assertThat(jdbc.queryForObject("SELECT CURRENT_USER()", String.class)).isEqualTo("weblog_test@127.0.0.1");
        assertThat(jdbc.queryForObject("SELECT @@port", Integer.class)).isEqualTo(3307);
    }

    @Test
    void usesRealIsolatedMysqlWithEncryptedTransportAndUnicode() {
        assertThat(jdbc.queryForObject("SELECT VERSION()", String.class)).startsWith("8.4.");
        assertThat(jdbc.queryForObject("SELECT @@character_set_database", String.class)).isEqualTo("utf8mb4");
        assertThat(jdbc.queryForObject("SELECT @@session.time_zone", String.class)).isEqualTo("+08:00");
        assertThat(jdbc.queryForMap("SHOW SESSION STATUS LIKE 'Ssl_cipher'").get("Value")).isNotEqualTo("");
        assertThatThrownBy(() -> jdbc.queryForList("SELECT id FROM weblog_dev.article LIMIT 0"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @Transactional
    void readsAccountWithoutExposingCredentialsAndChecksSessionVersion() {
        AdminUser user = createUser();
        AdminUser loaded = accounts.findByUsername(user.getUsername()).orElseThrow();
        assertThat(loaded.getEnabled()).isTrue();
        assertThat(loaded.getNickname()).isEqualTo("写作🌿");
        assertThat(loaded.getPasswordHash()).isEqualTo(user.getPasswordHash());
        assertThat(JsonUtil.toJsonString(loaded)).doesNotContain("passwordHash", "sessionVersion", "not-a-credential");
        assertThat(accounts.activeSession(user.getId(), 0).orElseThrow().getPasswordHash()).isNull();
        assertThat(accounts.activeSession(user.getId(), 1)).isEmpty();
        user.setEnabled(false);
        users.updateById(user);
        assertThat(accounts.activeSession(user.getId(), 0)).isEmpty();
    }

    @Test
    @Transactional
    void enforcesUniqueAccountAndArticleSlug() {
        AdminUser user = createUser();
        Article draft = draft(user);
        store.insert(draft);
        draft.setId(null);
        assertThatThrownBy(() -> articles.insert(draft)).isInstanceOf(DuplicateKeyException.class);
        user.setId(null);
        assertThatThrownBy(() -> users.insert(user)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @Transactional
    void checksStatusAndAuthorConstraints() {
        Article draft = draft(createUser());
        draft.setStatus(Article.Status.PUBLISHED);
        assertThatThrownBy(() -> articles.insert(draft)).isInstanceOf(DataAccessException.class);
        draft.setStatus(Article.Status.DRAFT);
        draft.setAuthorId(-1L);
        assertThatThrownBy(() -> articles.insert(draft)).isInstanceOf(DataAccessException.class);
    }

    @Test
    @Transactional
    void publishesAndWithdrawsWithoutOverwritingAConcurrentEdit() {
        Article draft = store.insert(draft(createUser()));
        assertThat(draft.getCreatedAt()).isNotNull();
        assertThat(draft.getVersion()).isOne();
        assertThat(store.published(draft.getSlug())).isEmpty();
        draft.setStatus(Article.Status.PUBLISHED);
        draft.setPublishedAt(LocalDateTime.of(2026, 12, 30, 18, 0));
        draft.setMarkdown("## 正文\n\n🍵");
        Article published = store.replace(draft).orElseThrow();
        assertThat(published.getVersion()).isEqualTo(2);
        assertThat(published.getPublishedAt()).isEqualTo(draft.getPublishedAt());
        assertThat(store.published(draft.getSlug()).orElseThrow().getMarkdown()).isEqualTo(draft.getMarkdown());
        assertThat(store.replace(draft)).isEmpty();
        published.setStatus(Article.Status.DRAFT);
        published.setPublishedAt(null);
        assertThat(store.replace(published).orElseThrow().getPublishedAt()).isNull();
        assertThat(store.published(draft.getSlug())).isEmpty();
    }

    @Test
    void rollsBackBothTablesOnFailure() {
        String name = UUID.randomUUID().toString();
        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
            AdminUser user = createUser(name);
            Article article = draft(user);
            article.setSlug(name);
            store.insert(article);
            assertThat(accounts.findByUsername(name)).isPresent();
            throw new IllegalStateException("测试回滚");
        })).isInstanceOf(IllegalStateException.class).hasMessage("测试回滚");
        assertThat(accounts.findByUsername(name)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM article WHERE slug=?", Integer.class, name)).isZero();
    }

    private AdminUser createUser() {
        return createUser(UUID.randomUUID().toString());
    }

    private AdminUser createUser(String name) {
        AdminUser user = new AdminUser();
        user.setUsername(name);
        user.setNickname("写作🌿");
        user.setPasswordHash("not-a-credential");
        users.insert(user);
        return user;
    }

    private Article draft(AdminUser author) {
        Article article = new Article();
        article.setTitle("测试写作");
        article.setSlug(UUID.randomUUID().toString());
        article.setMarkdown("草稿");
        article.setAuthorId(author.getId());
        return article;
    }
}
