package com.keyworddrill.learn;

import com.keyworddrill.exam.Card;
import com.keyworddrill.exam.CardRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class SessionService {

    public record SessionCard(Long cardId, String prompt, int answerLength, boolean review) {}

    private final ReviewStateRepository reviewStates;
    private final CardRepository cards;
    private final LearnerService learners;
    private final Clock clock;
    private final com.keyworddrill.billing.PassService passes;
    private final com.keyworddrill.exam.TopicRepository topics;

    public SessionService(ReviewStateRepository reviewStates, CardRepository cards, LearnerService learners, Clock clock,
                          com.keyworddrill.billing.PassService passes, com.keyworddrill.exam.TopicRepository topics) {
        this.passes = passes;
        this.topics = topics;
        this.reviewStates = reviewStates;
        this.cards = cards;
        this.learners = learners;
        this.clock = clock;
    }

    /** 복습할 카드를 먼저, 남는 자리는 새 카드로 채운다 */
    @Transactional(readOnly = true)
    public List<SessionCard> next(String learnerId, Long topicId, int size) {
        learners.require(learnerId);
        topics.findById(topicId).ifPresent(t -> passes.requireAccess(learnerId, t));
        int limit = Math.max(1, Math.min(size, 20));
        Instant now = Instant.now(clock);

        List<ReviewState> due = reviewStates.findDue(learnerId, topicId, now, PageRequest.of(0, limit));
        List<SessionCard> result = new ArrayList<>();
        if (!due.isEmpty()) {
            var byId = cards.findAllById(due.stream().map(ReviewState::getCardId).toList()).stream()
                    .collect(java.util.stream.Collectors.toMap(Card::getId, c -> c));
            for (ReviewState r : due) result.add(toSession(byId.get(r.getCardId()), true));
        }
        int remaining = limit - result.size();
        if (remaining > 0) {
            for (Card c : cards.findUnseen(learnerId, topicId, PageRequest.of(0, remaining))) {
                result.add(toSession(c, false));
            }
        }
        return result;
    }

    private static SessionCard toSession(Card c, boolean review) {
        // 정답은 보내지 않는다(개발자 도구로 보이면 게임이 안 됨). 글자 수만 힌트로 준다
        return new SessionCard(c.getId(), c.getPrompt(), c.getAnswer().length(), review);
    }
}
