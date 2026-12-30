CREATE TABLE category (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    version INT UNSIGNED NOT NULL DEFAULT 1,
    CONSTRAINT uq_category_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tag (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    version INT UNSIGNED NOT NULL DEFAULT 1,
    CONSTRAINT uq_tag_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE article
    ADD COLUMN category_id BIGINT,
    ADD INDEX idx_category_public (category_id, status, published_at DESC, id DESC),
    ADD CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES category(id);

CREATE TABLE article_tag (
    article_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    sort_order INT UNSIGNED NOT NULL,
    PRIMARY KEY (article_id, tag_id),
    INDEX idx_tag_article (tag_id, article_id),
    CONSTRAINT fk_link_article FOREIGN KEY (article_id) REFERENCES article(id),
    CONSTRAINT fk_link_tag FOREIGN KEY (tag_id) REFERENCES tag(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
