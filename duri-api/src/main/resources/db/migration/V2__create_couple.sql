-- 커플과 초대 코드. 시각은 UTC DATETIME(6)
-- 커플 행은 user_a_id = 작은 사용자 번호, user_b_id = 큰 사용자 번호로 정규화한다
CREATE TABLE couple
(
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    user_a_id        BIGINT      NOT NULL,
    user_b_id        BIGINT      NOT NULL,
    started_on       DATE        NULL COMMENT '사귄 날 (D-day 1일)',
    status           VARCHAR(20) NOT NULL COMMENT 'ACTIVE, DISCONNECTED',
    connected_at     DATETIME(6) NOT NULL,
    disconnected_at  DATETIME(6) NULL,
    -- 한 사람은 ACTIVE 커플 1개만: MySQL 에는 부분 유니크 인덱스가 없어 생성 컬럼으로 대신한다 (NULL 은 중복 허용)
    active_user_a_id BIGINT AS (IF(status = 'ACTIVE', user_a_id, NULL)) STORED,
    active_user_b_id BIGINT AS (IF(status = 'ACTIVE', user_b_id, NULL)) STORED,
    created_at       DATETIME(6) NOT NULL,
    updated_at       DATETIME(6) NOT NULL,
    deleted_at       DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_couple_active_user_a UNIQUE (active_user_a_id),
    CONSTRAINT uk_couple_active_user_b UNIQUE (active_user_b_id),
    CONSTRAINT fk_couple_user_a FOREIGN KEY (user_a_id) REFERENCES users (id),
    CONSTRAINT fk_couple_user_b FOREIGN KEY (user_b_id) REFERENCES users (id),
    INDEX idx_couple_pair (user_a_id, user_b_id),
    INDEX idx_couple_user_b (user_b_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE couple_invite
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    inviter_id BIGINT      NOT NULL,
    code       CHAR(6)     NOT NULL COMMENT '영문 대문자+숫자 6자리 (0 O 1 I L 제외)',
    expires_at DATETIME(6) NOT NULL,
    used_at    DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    deleted_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_couple_invite_code UNIQUE (code),
    CONSTRAINT fk_couple_invite_inviter FOREIGN KEY (inviter_id) REFERENCES users (id),
    INDEX idx_couple_invite_inviter (inviter_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
