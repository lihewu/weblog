package com.lihewu.weblogmodulecommon.persistence;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lihewu.weblogmodulecommon.persistence.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ArticleStore {
    private final ArticleMapper articles;

    public Optional<Article> published(String slug) {
        return Optional.ofNullable(articles.selectOne(Wrappers.<Article>lambdaQuery()
                .eq(Article::getStatus, Article.Status.PUBLISHED)
                .eq(Article::getSlug, slug)));
    }

    @Transactional
    public Article insert(Article article) {
        articles.insert(article);
        return articles.selectById(article.getId());
    }

    @Transactional
    public Optional<Article> replace(Article article) {
        if (articles.updateVersioned(article) == 0) return Optional.empty();
        return Optional.of(articles.selectById(article.getId()));
    }
}
