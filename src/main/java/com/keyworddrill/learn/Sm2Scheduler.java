package com.keyworddrill.learn;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

/**
 * SM-2 간격 반복(망각 곡선에 맞춰 복습 날짜를 늘려 가는 방식)의 단순화 버전.
 * 틀리면 10분 뒤 같은 세션에서 다시 나오고, 맞히면 1일 → 6일 → 이전 간격 × 쉬움 계수로 늘어난다.
 */
public final class Sm2Scheduler {

    static final BigDecimal MIN_EASE = new BigDecimal("1.30");
    static final Duration RETRY_AFTER_WRONG = Duration.ofMinutes(10);

    private Sm2Scheduler() {}

    public record Next(int repetitions, int intervalDays, BigDecimal ease, Instant dueAt) {}

    public static Next next(int repetitions, int intervalDays, BigDecimal ease, GradeResult result, Instant now) {
        int q = result.quality();
        // EF' = EF + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))
        double delta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02);
        BigDecimal newEase = ease.add(BigDecimal.valueOf(delta)).setScale(2, RoundingMode.HALF_UP);
        if (newEase.compareTo(MIN_EASE) < 0) newEase = MIN_EASE;

        if (!result.passed()) {
            return new Next(0, 0, newEase, now.plus(RETRY_AFTER_WRONG));
        }
        int newInterval = switch (repetitions) {
            case 0 -> 1;
            case 1 -> 6;
            default -> (int) Math.round(intervalDays * newEase.doubleValue());
        };
        return new Next(repetitions + 1, newInterval, newEase, now.plus(Duration.ofDays(newInterval)));
    }
}
