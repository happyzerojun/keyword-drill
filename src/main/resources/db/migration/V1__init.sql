CREATE TABLE exam (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    code    VARCHAR(40)  NOT NULL,
    name    VARCHAR(100) NOT NULL,
    CONSTRAINT uk_exam_code UNIQUE (code)
);

CREATE TABLE topic (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    exam_id    BIGINT       NOT NULL,
    name       VARCHAR(100) NOT NULL,
    sort_order INT          NOT NULL,
    CONSTRAINT fk_topic_exam FOREIGN KEY (exam_id) REFERENCES exam (id)
);
CREATE INDEX idx_topic_exam ON topic (exam_id, sort_order);

-- 카드 = 설명을 보고 키워드를 적는 문제 한 개 (직접 작성한 문제만 사용)
CREATE TABLE card (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    topic_id    BIGINT        NOT NULL,
    prompt      VARCHAR(500)  NOT NULL,
    answer      VARCHAR(100)  NOT NULL,
    aliases     VARCHAR(300)  NOT NULL DEFAULT '',
    explanation VARCHAR(500)  NOT NULL DEFAULT '',
    CONSTRAINT fk_card_topic FOREIGN KEY (topic_id) REFERENCES topic (id)
);
CREATE INDEX idx_card_topic ON card (topic_id);

-- 로그인 없이 쓰는 익명 학습자(브라우저에 id 보관). 나중에 카카오 로그인 회원과 연결
CREATE TABLE learner (
    id         VARCHAR(36) PRIMARY KEY,
    created_at TIMESTAMP   NOT NULL
);

-- 학습자 x 카드 복습 상태 (SM-2 간격 반복)
CREATE TABLE review_state (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    learner_id    VARCHAR(36)   NOT NULL,
    card_id       BIGINT        NOT NULL,
    repetitions   INT           NOT NULL,
    interval_days INT           NOT NULL,
    ease          DECIMAL(4, 2) NOT NULL,
    due_at        TIMESTAMP     NOT NULL,
    correct_count INT           NOT NULL,
    wrong_count   INT           NOT NULL,
    version       BIGINT        NOT NULL,
    CONSTRAINT uk_review_learner_card UNIQUE (learner_id, card_id),
    CONSTRAINT fk_review_learner FOREIGN KEY (learner_id) REFERENCES learner (id),
    CONSTRAINT fk_review_card FOREIGN KEY (card_id) REFERENCES card (id)
);
-- "오늘 복습할 카드" 조회: WHERE learner_id = ? AND due_at <= now ORDER BY due_at
CREATE INDEX idx_review_due ON review_state (learner_id, due_at);

-- 제출 기록. client_attempt_id UNIQUE로 같은 제출이 두 번 와도 한 번만 반영
CREATE TABLE attempt (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    learner_id        VARCHAR(36)  NOT NULL,
    card_id           BIGINT       NOT NULL,
    client_attempt_id VARCHAR(36)  NOT NULL,
    input             VARCHAR(200) NOT NULL,
    result            VARCHAR(10)  NOT NULL,
    created_at        TIMESTAMP    NOT NULL,
    CONSTRAINT uk_attempt_client UNIQUE (learner_id, client_attempt_id),
    CONSTRAINT fk_attempt_learner FOREIGN KEY (learner_id) REFERENCES learner (id),
    CONSTRAINT fk_attempt_card FOREIGN KEY (card_id) REFERENCES card (id)
);
CREATE INDEX idx_attempt_learner_time ON attempt (learner_id, created_at);
