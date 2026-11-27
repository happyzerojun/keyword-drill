package com.keyworddrill.learn;

import com.keyworddrill.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

/**
 * 트랜잭션 밖에서 재시도한다. 트랜잭션 안에서 잡으면 이미 롤백 표시가 된 트랜잭션을 계속 쓰게 된다.
 * - 낙관적 락 충돌: 같은 카드에 동시 제출 → 다시 읽어서 반영
 * - UNIQUE 위반: 같은 제출 id 동시 도착, 또는 첫 복습 상태 동시 생성 → 다시 읽으면 기존 행을 찾는다
 */
@Component
public class AnswerFacade {

    private static final Logger log = LoggerFactory.getLogger(AnswerFacade.class);
    static final int MAX_TRIES = 3;

    private final AnswerService service;

    public AnswerFacade(AnswerService service) {
        this.service = service;
    }

    public AnswerResult answer(String learnerId, Long cardId, String clientAttemptId, String input, PlayMode mode) {
        RuntimeException last = null;
        for (int i = 1; i <= MAX_TRIES; i++) {
            try {
                return service.answerOnce(learnerId, cardId, clientAttemptId, input, mode);
            } catch (ObjectOptimisticLockingFailureException | DataIntegrityViolationException e) {
                last = e;
                log.info("answer retry {}/{} learner={} card={} cause={}", i, MAX_TRIES, learnerId, cardId,
                        e.getClass().getSimpleName());
            }
        }
        log.warn("answer gave up learner={} card={}", learnerId, cardId, last);
        throw new ApiException(HttpStatus.CONFLICT, "ANSWER_CONFLICT", "동시에 제출이 몰렸습니다. 다시 시도해 주세요.");
    }
}
