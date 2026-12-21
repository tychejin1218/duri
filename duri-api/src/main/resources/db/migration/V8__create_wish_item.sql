-- 위시리스트 항목. 커플이 함께 쓴다. event_id 는 "일정 잡기"로 만든 일정, done_at 은 다녀온 시각
CREATE TABLE wish_item
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    couple_id  BIGINT       NOT NULL,
    created_by BIGINT       NOT NULL COMMENT '만든 사람',
    title      VARCHAR(100) NOT NULL,
    place      VARCHAR(100) NULL,
    url        VARCHAR(500) NULL,
    memo       VARCHAR(500) NULL,
    event_id   BIGINT       NULL COMMENT '연결한 일정',
    done_at    DATETIME(6)  NULL COMMENT '다녀온 시각',
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    deleted_at DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_wish_item_couple FOREIGN KEY (couple_id) REFERENCES couple (id),
    CONSTRAINT fk_wish_item_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_wish_item_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE SET NULL,
    INDEX idx_wish_item_couple (couple_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
