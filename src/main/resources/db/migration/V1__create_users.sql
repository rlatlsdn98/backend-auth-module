CREATE TABLE users
(
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '사용자 고유 ID',

    issuer        VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin
                               NOT NULL COMMENT '인증 제공자',

    subject       VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin
                               NOT NULL COMMENT '인증 제공자의 사용자 고유 식별자',

    email         VARCHAR(320) NOT NULL COMMENT '이메일',

    display_name  VARCHAR(120) NULL COMMENT '사용자 표시 이름',

    role          VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '사용자 권한',

    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT '계정 상태',

    created_at    DATETIME(6) NOT NULL COMMENT '생성 일시',

    updated_at    DATETIME(6) NOT NULL COMMENT '수정 일시',

    last_login_at DATETIME(6) NOT NULL COMMENT '마지막 로그인 일시',

    PRIMARY KEY (id),

    CONSTRAINT uk_users_issuer_subject
        UNIQUE (issuer, subject)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='사용자 정보';