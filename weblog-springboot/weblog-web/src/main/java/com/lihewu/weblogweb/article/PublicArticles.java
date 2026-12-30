package com.lihewu.weblogweb.article;

import com.lihewu.weblogmodulecommon.exception.BizException;
import com.lihewu.weblogmodulecommon.persistence.Article;
import com.lihewu.weblogmodulecommon.persistence.ArticleStore;
import com.lihewu.weblogmodulecommon.persistence.mapper.ArticleMapper;
import com.lihewu.weblogmodulecommon.utils.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicArticles {
    private final ArticleMapper articles;
    private final ArticleStore store;

    public record Card(String slug, String title, String summary, String cover,
                       LocalDateTime publishedAt, int characterCount) {
        static Card from(Article article) {
            String body = article.getMarkdown();
            int length = body == null ? article.getCharacterCount() : body.codePointCount(0, body.length());
            return new Card(article.getSlug(), article.getTitle(), article.getSummary(), article.getCover(),
                    article.getPublishedAt(), length);
        }
    }

    public record Link(String slug, String title) {
        static Link from(Article article) {
            return article == null ? null : new Link(article.getSlug(), article.getTitle());
        }
    }

    public record Detail(Card article, String markdown, Link newer, Link older) {}
    public record Archive(String slug, String title, LocalDateTime publishedAt) {}

    public PageResult<Card> list(int page, int size, String query) {
        long offset = PageResult.offset(page, size);
        List<String> terms = terms(query);
        var cards = articles.publicPage(terms, offset, size).stream().map(Card::from).toList();
        return new PageResult<>(cards, articles.publicCount(terms), page, size);
    }

    public List<Card> latest(int limit) {
        if (limit < 1 || limit > 20) throw new BizException(PARAM_NOT_VALID);
        return articles.publicPage(List.of(), 0, limit).stream().map(Card::from).toList();
    }

    public PageResult<Archive> archives(int page, int size) {
        long offset = PageResult.offset(page, size);
        var entries = articles.publicPage(List.of(), offset, size).stream()
                .map(a -> new Archive(a.getSlug(), a.getTitle(), a.getPublishedAt())).toList();
        return new PageResult<>(entries, articles.publicCount(List.of()), page, size);
    }

    public Detail read(String slug) {
        if (slug.length() > 120 || !slug.matches("[a-z0-9]+(-[a-z0-9]+)*")) throw new BizException(ARTICLE_MISSING);
        Article article = store.published(slug).orElseThrow(() -> new BizException(ARTICLE_MISSING));
        LocalDateTime date = article.getPublishedAt();
        return new Detail(Card.from(article), article.getMarkdown(),
                Link.from(articles.adjacent(date, article.getId(), true)),
                Link.from(articles.adjacent(date, article.getId(), false)));
    }

    private List<String> terms(String query) {
        if (query.length() > 160) throw new BizException(PARAM_NOT_VALID);
        var terms = Arrays.stream(Normalizer.normalize(query, Normalizer.Form.NFKC).strip().split("(?U)\\s+"))
                .filter(term -> !term.isBlank()).distinct().toList();
        if (terms.size() > 10) throw new BizException(PARAM_NOT_VALID);
        return terms;
    }
}
