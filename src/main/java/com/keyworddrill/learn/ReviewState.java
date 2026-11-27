package com.keyworddrill.learn;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class ReviewState {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String learnerId;
    private Long cardId;
    private int repetitions;
    private int intervalDays;
    private BigDecimal ease;
    private Instant dueAt;
    private int correctCount;
    private int wrongCount;

    /** 같은 카드에 대한 동시 제출이 서로의 갱신을 덮어쓰지 않도록 낙관적 락 */
    @Version
    private Long version;

    protected ReviewState() {}

    public static ReviewState first(String learnerId, Long cardId, Instant now) {
        ReviewState r = new ReviewState();
        r.learnerId = learnerId;
        r.cardId = cardId;
        r.repetitions = 0;
        r.intervalDays = 0;
        r.ease = new BigDecimal("2.50");
        r.dueAt = now;
        return r;
    }

    public void apply(GradeResult result, Instant now) {
        var next = Sm2Scheduler.next(repetitions, intervalDays, ease, result, now);
        repetitions = next.repetitions();
        intervalDays = next.intervalDays();
        ease = next.ease();
        dueAt = next.dueAt();
        if (result.passed()) correctCount++; else wrongCount++;
    }

    public Long getCardId() { return cardId; }
    public Instant getDueAt() { return dueAt; }
    public int getCorrectCount() { return correctCount; }
    public int getWrongCount() { return wrongCount; }
    public int getIntervalDays() { return intervalDays; }
}
