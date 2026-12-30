package com.lihewu.weblogmoduleadmin.article;

import com.lihewu.weblogmodulecommon.exception.BizException;
import com.lihewu.weblogmodulecommon.persistence.Article;
import com.lihewu.weblogmodulecommon.persistence.ArticleStore;
import com.lihewu.weblogmodulecommon.persistence.mapper.ArticleMapper;
import com.lihewu.weblogmodulecommon.utils.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum.*;
import static com.lihewu.weblogmodulecommon.persistence.Article.Status.*;

@Service
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleMapper articles;
    private final ArticleStore store;
    private final TopicService topics;

    public record Row(String id, String title, String slug, Article.Status status, int version,
                      LocalDateTime updatedAt, LocalDateTime publishedAt) {
        static Row from(Article a) {
            return new Row(a.getId().toString(), a.getTitle(), a.getSlug(), a.getStatus(),
                    a.getVersion(), a.getUpdatedAt(), a.getPublishedAt());
        }
    }

    public record Detail(String id, String title, String slug, String summary, String markdown, String cover,
                         Article.Status status, int version, LocalDateTime createdAt,
                         LocalDateTime updatedAt, LocalDateTime publishedAt,
                         TopicService.Selected topics) {}

    private Detail detail(Article a) {
        return new Detail(a.getId().toString(), a.getTitle(), a.getSlug(), a.getSummary(), a.getMarkdown(),
                a.getCover(), a.getStatus(), a.getVersion(), a.getCreatedAt(), a.getUpdatedAt(), a.getPublishedAt(),
                topics.selected(a.getId(), a.getCategoryId()));
    }

    @Transactional(readOnly = true)
    public PageResult<Row> list(int page, int size, String query, Article.Status status) {
        long offset = PageResult.offset(page, size);
        if (query.length() > 160) throw new BizException(PARAM_NOT_VALID);
        String title = query.strip();
        var rows = articles.adminPage(title, status, offset, size).stream().map(Row::from).toList();
        return new PageResult<>(rows, articles.adminCount(title, status), page, size);
    }

    @Transactional(readOnly = true)
    public Detail get(long id) {
        return detail(requireArticle(id));
    }

    @Transactional
    public Detail create(long authorId, ArticleForm form) {
        if (form.version() != null) throw new BizException(PARAM_NOT_VALID);
        Article article = new Article();
        article.setAuthorId(authorId);
        article.setStatus(DRAFT);
        apply(article, form);
        try {
            Article saved = store.insert(article);
            return withTags(saved, form.topics());
        } catch (DuplicateKeyException duplicate) {
            throw new BizException(SLUG_CONFLICT);
        }
    }

    @Transactional
    public Detail edit(long id, ArticleForm form) {
        if (form.version() == null) throw new BizException(PARAM_NOT_VALID);
        Article article = requireVersion(id, form.version());
        apply(article, form);
        return withTags(save(article), form.topics());
    }

    @Transactional
    public Detail publish(long id, int version) {
        Article article = requireVersion(id, version);
        if (article.getStatus() != DRAFT) throw new BizException(ARTICLE_STATE);
        article.setStatus(PUBLISHED);
        article.setPublishedAt(LocalDateTime.now(ZoneOffset.ofHours(8)));
        return detail(save(article));
    }

    @Transactional
    public Detail withdraw(long id, int version) {
        Article article = requireVersion(id, version);
        if (article.getStatus() != PUBLISHED) throw new BizException(ARTICLE_STATE);
        article.setStatus(DRAFT);
        article.setPublishedAt(null);
        return detail(save(article));
    }

    private Article requireArticle(long id) {
        if (id < 1) throw new BizException(PARAM_NOT_VALID);
        Article article = articles.selectById(id);
        if (article == null) throw new BizException(ARTICLE_MISSING);
        return article;
    }

    private Article requireVersion(long id, int version) {
        Article article = requireArticle(id);
        if (article.getVersion() != version) throw new BizException(ARTICLE_CHANGED);
        return article;
    }

    private void apply(Article article, ArticleForm form) {
        // 老版本客户端省略 topics 时，原关联保持不变。
        if (form.topics() != null) {
            topics.validateAndLock(form.topics());
            article.setCategoryId(form.topics().categoryId());
        }
        article.setTitle(form.title().strip());
        article.setSlug(form.slug());
        article.setSummary(form.summary() == null ? "" : form.summary().strip());
        article.setMarkdown(form.markdown());
        article.setCover(form.cover() == null ? "desk" : form.cover());
    }

    private Detail withTags(Article article, TopicService.Selection selection) {
        if (selection != null) topics.saveTags(article.getId(), selection.tagIds());
        return detail(article);
    }

    private Article save(Article article) {
        if (article.getStatus() == PUBLISHED && article.getMarkdown().isBlank()) throw new BizException(EMPTY_ARTICLE);
        try {
            return store.replace(article).orElseThrow(() -> new BizException(ARTICLE_CHANGED));
        } catch (DuplicateKeyException duplicate) {
            throw new BizException(SLUG_CONFLICT);
        }
    }
}
