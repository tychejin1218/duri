-- 음력 생일·기념일. 날짜 컬럼(birthday, date)은 음력이어도 처음 날의 양력 날짜다
ALTER TABLE users
    ADD COLUMN birthday_lunar BOOLEAN NOT NULL DEFAULT FALSE COMMENT '생일을 음력으로 챙기는지' AFTER birthday;

ALTER TABLE anniversary
    ADD COLUMN is_lunar BOOLEAN NOT NULL DEFAULT FALSE COMMENT '음력으로 챙기는지' AFTER date;
