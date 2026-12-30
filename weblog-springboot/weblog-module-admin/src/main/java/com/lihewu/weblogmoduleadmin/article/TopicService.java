package com.lihewu.weblogmoduleadmin.article;

import com.lihewu.weblogmodulecommon.exception.BizException;
import com.lihewu.weblogmodulecommon.persistence.mapper.TopicMapper;
import com.lihewu.weblogmodulecommon.persistence.mapper.TopicMapper.Topic;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;

import static com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum.*;

@Service
@RequiredArgsConstructor
public class TopicService {
    private final TopicMapper topics;

    public enum Kind { CATEGORY, TAG }
    public record Catalog(List<Topic> categories, List<Topic> tags) {}
    public record Selection(@Positive(message = "分类编号无效") Long categoryId,
            @NotNull(message = "缺少标签列表") @Size(max = 10, message = "每篇最多选择 10 个标签")
            List<@NotNull(message = "标签编号无效") @Positive(message = "标签编号无效") Long> tagIds) {}
    public record Selected(String categoryId, List<String> tagIds) {}

    @Transactional(readOnly = true)
    public Catalog catalog() {
        return new Catalog(topics.categories(), topics.tags());
    }

    @Transactional
    public void create(Kind kind, String input) {
        String name = normalize(input);
        try {
            if (kind == Kind.CATEGORY) topics.createCategory(name);
            else topics.createTag(name);
        } catch (DuplicateKeyException ex) {
            throw new BizException(TOPIC_DUPLICATE);
        }
    }

    @Transactional
    public void update(Kind kind, long id, String input, int version, boolean enabled) {
        String name = normalize(input);
        boolean category = kind == Kind.CATEGORY;
        Boolean exists = category ? topics.lockCategory(id) : topics.lockTag(id);
        if (exists == null) throw new BizException(TOPIC_MISSING);
        if (!enabled && (category ? topics.categoryReference(id) : topics.tagReference(id)) != null) {
            throw new BizException(TOPIC_USED);
        }
        try {
            int affected = category ? topics.editCategory(id, name, version, enabled)
                    : topics.editTag(id, name, version, enabled);
            if (affected != 1) throw new BizException(TOPIC_CHANGED);
        } catch (DuplicateKeyException ex) {
            throw new BizException(TOPIC_DUPLICATE);
        }
    }

    private String normalize(String input) {
        String name = Normalizer.normalize(input, Normalizer.Form.NFKC).strip();
        if (name.isBlank() || name.length() > 40 || name.chars().anyMatch(Character::isISOControl)) {
            throw new BizException(PARAM_NOT_VALID);
        }
        return name;
    }

    // 由文章写事务调用。先锁分类，再按固定顺序锁标签，停用与关联不能交错生效。
    void validateAndLock(Selection selection) {
        if (selection.categoryId() != null && !Boolean.TRUE.equals(topics.lockCategory(selection.categoryId()))) {
            throw new BizException(TOPIC_UNAVAILABLE);
        }
        List<Long> ids = selection.tagIds();
        if (new HashSet<>(ids).size() != ids.size()) throw new BizException(PARAM_NOT_VALID);
        for (long id : ids.stream().sorted().toList()) {
            if (!Boolean.TRUE.equals(topics.lockTag(id))) throw new BizException(TOPIC_UNAVAILABLE);
        }
    }

    void saveTags(long articleId, List<Long> ids) {
        if (topics.tagIds(articleId).equals(ids.stream().map(String::valueOf).toList())) return;
        topics.detachTags(articleId);
        for (int index = 0; index < ids.size(); index++) topics.attachTag(articleId, ids.get(index), index);
    }

    Selected selected(long articleId, Long categoryId) {
        return new Selected(categoryId == null ? null : categoryId.toString(), topics.tagIds(articleId));
    }
}
