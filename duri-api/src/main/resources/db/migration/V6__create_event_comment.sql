-- 일정 댓글. 반복 일정은 회차마다 따로 달고 occurrence_start_at 에 회차의 원래 시작을 둔다 (반복 아니면 NULL)
CREATE TABLE event_comment
(
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    event_id            BIGINT        NOT NULL,
    user_id             BIGINT        NOT NULL COMMENT '작성자',
    occurrence_start_at DATETIME(6)   NULL COMMENT '반복 회차의 원래 시작',
    content             VARCHAR(1000) NOT NULL,
    created_at          DATETIME(6)   NOT NULL,
    updated_at          DATETIME(6)   NOT NULL,
    deleted_at          DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_event_comment_event FOREIGN KEY (event_id) REFERENCES event (id),
    CONSTRAINT fk_event_comment_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX idx_event_comment_event (event_id, occurrence_start_at, id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
