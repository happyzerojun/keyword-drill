package com.keyworddrill.learn;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Attempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String learnerId;
    private Long cardId;
    private String clientAttemptId;
    private String input;
    @Enumerated(EnumType.STRING)
    private GradeResult result;
    private Instant createdAt;

    protected Attempt() {}

    public Attempt(String learnerId, Long cardId, String clientAttemptId, String input, GradeResult result, Instant now) {
        this.learnerId = learnerId;
        this.cardId = cardId;
        this.clientAttemptId = clientAttemptId;
        this.input = input;
        this.result = result;
        this.createdAt = now;
    }

    public Long getCardId() { return cardId; }
    public GradeResult getResult() { return result; }
}
