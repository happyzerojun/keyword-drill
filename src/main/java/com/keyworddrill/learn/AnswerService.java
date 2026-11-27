package com.keyworddrill.learn;

import com.keyworddrill.common.ApiException;
import com.keyworddrill.exam.Card;
import com.keyworddrill.exam.CardRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * 답안 한 건을 하나의 트랜잭션으로 처리한다: 제출 기록 저장 + 복습 상태 갱신.
 * 둘 중 하나라도 실패하면 둘 다 롤백된다(기록만 남고 일정이 안 바뀌는 상태를 막음).
 */
@Service
public class AnswerService {

    private final CardRepository cards;
    private final ReviewStateRepository reviewStates;
    private final AttemptRepository attempts;
    private final LearnerService learners;
    private final KeywordGrader grader;
    private final Clock clock;

    public AnswerService(CardRepository cards, ReviewStateRepository reviewStates, AttemptRepository attempts,
                         LearnerService learners, KeywordGrader grader, Clock clock) {
        this.cards = cards;
        this.reviewStates = reviewStates;
        this.attempts = attempts;
        this.learners = learners;
        this.grader = grader;
        this.clock = clock;
    }

    @Transactional
    public AnswerResult answerOnce(String learnerId, Long cardId, String clientAttemptId, String input, PlayMode mode) {
        learners.require(learnerId);
        Card card = cards.findById(cardId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CARD_NOT_FOUND", "없는 문제입니다."));

        // 같은 제출(네트워크 재시도, 엔터 두 번)은 처음 결과를 그대로 돌려준다
        var previous = attempts.findByLearnerIdAndClientAttemptId(learnerId, clientAttemptId);
        if (previous.isPresent()) {
            if (!previous.get().getCardId().equals(cardId)) {
                throw new ApiException(HttpStatus.CONFLICT, "ATTEMPT_ID_REUSED", "다른 문제에 이미 쓴 제출 id입니다.");
            }
            // 받아쓰기에서 맞힌 경우엔 복습 상태가 없을 수 있다
            ReviewState state = reviewStates.findByLearnerIdAndCardId(learnerId, cardId).orElse(null);
            return toResult(card, previous.get().getResult(), state, true);
        }

        Instant now = Instant.now(clock);
        GradeResult result = grader.grade(input, card.acceptedAnswers());

        var existing = reviewStates.findByLearnerIdAndCardId(learnerId, cardId);
        ReviewState state = existing.orElse(null);
        // 받아쓰기는 보고 쓰는 것이라 맞혀도 일정을 늘리지 않는다. 놓쳤을 때만 복습 대상으로 잡는다
        if (mode == PlayMode.RECALL || !result.passed()) {
            state = existing.orElseGet(() -> ReviewState.first(learnerId, cardId, now));
            state.apply(result, now);
            reviewStates.save(state);
        }
        attempts.save(new Attempt(learnerId, cardId, clientAttemptId, input, result, mode, now));
        // 제약 위반·버전 충돌을 여기서 터뜨려 Facade가 재시도할 수 있게 한다
        reviewStates.flush();
        return toResult(card, result, state, false);
    }

    private static AnswerResult toResult(Card card, GradeResult result, ReviewState state, boolean replayed) {
        return new AnswerResult(card.getId(), result, card.getAnswer(), card.getExplanation(),
                state == null ? 0 : state.getIntervalDays(), state == null ? null : state.getDueAt(), replayed);
    }
}
