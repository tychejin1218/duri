-- 일정. 시각은 UTC DATETIME(6)
-- 종일 일정은 start_date·end_date(끝 포함)가 기준이고, start_at·end_at 은 일정 timezone 의
-- 시작일 0시 ~ 끝 다음날 0시로 계산한 조회용 경계다. 반복(rrule) 컬럼은 반복 단계에서 추가한다
CREATE TABLE event
(
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    couple_id   BIGINT        NOT NULL,
    owner_id    BIGINT        NOT NULL COMMENT '만든 사람',
    visibility  VARCHAR(20)   NOT NULL COMMENT 'SHARED, PUBLIC, BUSY, PRIVATE',
    title       VARCHAR(100)  NOT NULL,
    description VARCHAR(2000) NULL,
    location    VARCHAR(100)  NULL,
    all_day     BOOLEAN       NOT NULL,
    start_at    DATETIME(6)   NOT NULL,
    end_at      DATETIME(6)   NOT NULL,
    start_date  DATE          NULL COMMENT '종일 일정 시작일',
    end_date    DATE          NULL COMMENT '종일 일정 끝 날짜 (포함)',
    timezone    VARCHAR(50)   NOT NULL,
    version     BIGINT        NOT NULL DEFAULT 0,
    created_at  DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NOT NULL,
    deleted_at  DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_event_couple FOREIGN KEY (couple_id) REFERENCES couple (id),
    CONSTRAINT fk_event_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    INDEX idx_event_couple_start (couple_id, start_at),
    INDEX idx_event_owner_start (owner_id, start_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
