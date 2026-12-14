-- 직접 추가한 기념일(CUSTOM). 자동 기념일(100일 단위·주년)과 생일은 조회할 때 계산하므로 저장하지 않는다
CREATE TABLE anniversary
(
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    couple_id     BIGINT      NOT NULL,
    created_by    BIGINT      NOT NULL COMMENT '만든 사람',
    title         VARCHAR(50) NOT NULL,
    date          DATE        NOT NULL,
    repeat_yearly BOOLEAN     NOT NULL,
    created_at    DATETIME(6) NOT NULL,
    updated_at    DATETIME(6) NOT NULL,
    deleted_at    DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_anniversary_couple FOREIGN KEY (couple_id) REFERENCES couple (id),
    CONSTRAINT fk_anniversary_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    INDEX idx_anniversary_couple (couple_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
