package com.keyworddrill.learn;

import com.keyworddrill.exam.Card;
import com.keyworddrill.exam.CardRepository;
import com.keyworddrill.exam.Topic;
import com.keyworddrill.exam.TopicRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatsService {

    public record TopicStat(Long topicId, String topicName, long attempts, long passed, int accuracyPercent) {}
    public record WeakCard(Long cardId, String prompt, String answer, int wrongCount, int correctCount) {}
    public record Stats(long totalAttempts, long last24h, List<TopicStat> topics, List<WeakCard> weakest) {}

    private final AttemptRepository attempts;
    private final ReviewStateRepository reviewStates;
    private final TopicRepository topics;
    private final CardRepository cards;
    private final LearnerService learners;
    private final Clock clock;

    public StatsService(AttemptRepository attempts, ReviewStateRepository reviewStates, TopicRepository topics,
                        CardRepository cards, LearnerService learners, Clock clock) {
        this.attempts = attempts;
        this.reviewStates = reviewStates;
        this.topics = topics;
        this.cards = cards;
        this.learners = learners;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Stats of(String learnerId) {
        learners.require(learnerId);
        Map<Long, String> topicNames = topics.findAll().stream().collect(Collectors.toMap(Topic::getId, Topic::getName));
        List<TopicStat> topicStats = attempts.topicAccuracy(learnerId).stream()
                .map(row -> {
                    Long topicId = (Long) row[0];
                    long total = ((Number) row[1]).longValue();
                    long passed = ((Number) row[2]).longValue();
                    return new TopicStat(topicId, topicNames.get(topicId), total, passed,
                            total == 0 ? 0 : (int) Math.round(passed * 100.0 / total));
                })
                .sorted((a, b) -> Integer.compare(a.accuracyPercent(), b.accuracyPercent()))
                .toList();

        List<ReviewState> weak = reviewStates.findWeakest(learnerId, PageRequest.of(0, 5));
        Map<Long, Card> cardById = cards.findAllById(weak.stream().map(ReviewState::getCardId).toList()).stream()
                .collect(Collectors.toMap(Card::getId, Function.identity()));
        List<WeakCard> weakest = weak.stream()
                .map(r -> {
                    Card c = cardById.get(r.getCardId());
                    return new WeakCard(c.getId(), c.getPrompt(), c.getAnswer(), r.getWrongCount(), r.getCorrectCount());
                })
                .toList();

        Instant now = Instant.now(clock);
        return new Stats(attempts.countByLearnerId(learnerId), attempts.countSince(learnerId, now.minus(Duration.ofHours(24))),
                topicStats, weakest);
    }
}
