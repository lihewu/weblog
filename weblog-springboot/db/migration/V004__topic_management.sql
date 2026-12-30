-- 已有文章的分类与标签保持启用。取消关联只停用关联记录。
ALTER TABLE category ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT ck_category_enabled CHECK (enabled IN (0, 1));
ALTER TABLE tag ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT ck_tag_enabled CHECK (enabled IN (0, 1));
ALTER TABLE article_tag ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT ck_link_active CHECK (active IN (0, 1));
