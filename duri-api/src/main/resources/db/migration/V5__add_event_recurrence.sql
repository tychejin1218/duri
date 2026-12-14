-- 반복 일정. 회차는 저장하지 않고 규칙만 저장한다 (docs/spec.md "반복 일정")
ALTER TABLE event
    ADD COLUMN rrule              VARCHAR(100) NULL COMMENT 'RFC 5545 부분 집합: FREQ=DAILY|WEEKLY|MONTHLY|YEARLY[;UNTIL=yyyyMMdd]' AFTER timezone,
    ADD COLUMN recurrence_end_at  DATETIME(6)  NULL COMMENT '마지막 회차가 끝나는 시각 (종료 없음이면 NULL)' AFTER rrule,
    ADD COLUMN exception_revision INT          NOT NULL DEFAULT 0 COMMENT '이 일정만 수정·삭제 횟수 (시리즈 version 을 올리려고 둔다)' AFTER recurrence_end_at,
    ADD INDEX idx_event_couple_recurrence_end (couple_id, recurrence_end_at);

-- 반복 중 특정 회차만 바꾸거나 지운 기록. original_start_at 은 그 회차의 원래 시작
CREATE TABLE event_exception
(
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    event_id          BIGINT        NOT NULL,
    original_start_at DATETIME(6)   NOT NULL,
    cancelled         BOOLEAN       NOT NULL,
    title             VARCHAR(100)  NULL,
    description       VARCHAR(2000) NULL,
    location          VARCHAR(100)  NULL,
    all_day           BOOLEAN       NULL,
    start_at          DATETIME(6)   NULL,
    end_at            DATETIME(6)   NULL,
    start_date        DATE          NULL,
    end_date          DATE          NULL,
    created_at        DATETIME(6)   NOT NULL,
    updated_at        DATETIME(6)   NOT NULL,
    deleted_at        DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_event_exception_event FOREIGN KEY (event_id) REFERENCES event (id),
    CONSTRAINT uk_event_exception_original UNIQUE (event_id, original_start_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
