package com.keyworddrill.learn;

import java.time.Instant;

public record AnswerResult(
        Long cardId,
        GradeResult result,
        String answer,
        String explanation,
        int intervalDays,
        Instant nextDueAt,
        boolean replayed) {}
