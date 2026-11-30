package com.keyworddrill.learn;

import com.keyworddrill.exam.Card;
import com.keyworddrill.exam.CardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class GameService {

    /**
     * keyword: 받아쓰기 모드에서만 채운다(떠올리기 모드에선 정답이 화면 밖으로 새면 안 됨).
     * answerHashes: 정규화한 정답·동의어의 SHA-256. 브라우저가 입력을 같은 방식으로 해시해 즉시 판정한다.
     */
    public record GameCard(Long cardId, Long topicId, String prompt, String keyword, int answerLength,
                           List<String> answerHashes, boolean review, String source) {}

    static final int MAX_CARDS = 400;

    private final CardRepository cards;
    private final ReviewStateRepository reviewStates;
    private final LearnerService learners;
    private final Clock clock;
    private final com.keyworddrill.billing.PassService passes;

    public GameService(CardRepository cards, ReviewStateRepository reviewStates, LearnerService learners, Clock clock,
                       com.keyworddrill.billing.PassService passes) {
        this.passes = passes;
        this.cards = cards;
        this.reviewStates = reviewStates;
        this.learners = learners;
        this.clock = clock;
    }

    /** 복습 시점이 된 카드를 앞에, 나머지는 섞어서 뒤에 둔다 */
    @Transactional(readOnly = true)
    public List<GameCard> cards(String learnerId, Long topicId, PlayMode mode) {
        learners.require(learnerId);
        List<Card> pool = topicId == null ? cards.findAllWithTopic() : cards.findByTopicIdWithTopic(topicId);
        boolean pass = passes.hasActivePass(learnerId);
        if (topicId != null && !pool.isEmpty()) {
            passes.requireAccess(learnerId, pool.get(0).getTopic()); // 잠긴 주제를 직접 고르면 402
        } else if (!pass) {
            pool = pool.stream().filter(c -> c.getTopic().isFree()).toList(); // '전체'는 열린 주제만
        }
        Set<Long> due = new HashSet<>(reviewStates.findDueCardIds(learnerId, Instant.now(clock)));

        List<Card> first = new ArrayList<>(), rest = new ArrayList<>();
        for (Card c : pool) (due.contains(c.getId()) ? first : rest).add(c);
        Random rnd = ThreadLocalRandom.current();
        Collections.shuffle(first, rnd);
        Collections.shuffle(rest, rnd);
        first.addAll(rest);

        return first.stream().limit(MAX_CARDS).map(c -> new GameCard(
                c.getId(), c.getTopic().getId(), c.getPrompt(),
                mode == PlayMode.DICTATION ? c.getAnswer() : null,
                c.getAnswer().length(),
                c.acceptedAnswers().stream().map(KeywordGrader::hash).distinct().toList(),
                due.contains(c.getId()), c.getSource())).toList();
    }
}
