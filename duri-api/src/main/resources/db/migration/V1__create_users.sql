-- 사용자 (소셜 로그인 계정). 시각은 UTC DATETIME(6)
CREATE TABLE users
(
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    email             VARCHAR(255) NULL COMMENT '제공자가 준 이메일. 카카오는 동의하지 않으면 없다',
    nickname          VARCHAR(50)  NOT NULL,
    profile_image_url VARCHAR(500) NULL,
    birthday          DATE         NULL,
    provider          VARCHAR(20)  NOT NULL COMMENT 'KAKAO, GOOGLE, APPLE, DEV',
    provider_id       VARCHAR(100) NOT NULL COMMENT '제공자 쪽 사용자 식별자',
    timezone          VARCHAR(50)  NOT NULL DEFAULT 'Asia/Seoul',
    color             VARCHAR(7)   NULL COMMENT '일정 표시 색 (#RRGGBB)',
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    deleted_at        DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_provider UNIQUE (provider, provider_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
