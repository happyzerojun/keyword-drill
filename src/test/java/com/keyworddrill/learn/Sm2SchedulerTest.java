package com.keyworddrill.learn;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class Sm2SchedulerTest {

    private static final Instant NOW = Instant.parse("2026-11-27T00:00:00Z");

    @Test
    void 연속으로_맞히면_1일_6일_그다음은_쉬움계수만큼_늘어난다() {
        var s1 = Sm2Scheduler.next(0, 0, new BigDecimal("2.50"), GradeResult.CORRECT, NOW);
        var s2 = Sm2Scheduler.next(s1.repetitions(), s1.intervalDays(), s1.ease(), GradeResult.CORRECT, NOW);
        var s3 = Sm2Scheduler.next(s2.repetitions(), s2.intervalDays(), s2.ease(), GradeResult.CORRECT, NOW);
        assertThat(s1.intervalDays()).isEqualTo(1);
        assertThat(s2.intervalDays()).isEqualTo(6);
        assertThat(s3.intervalDays()).isEqualTo(17); // 6 × 2.80
        assertThat(s3.dueAt()).isEqualTo(NOW.plus(Duration.ofDays(17)));
    }

    @Test
    void 틀리면_반복이_초기화되고_10분_뒤_다시_나온다() {
        var s = Sm2Scheduler.next(3, 15, new BigDecimal("2.50"), GradeResult.WRONG, NOW);
        assertThat(s.repetitions()).isZero();
        assertThat(s.dueAt()).isEqualTo(NOW.plus(Duration.ofMinutes(10)));
        assertThat(s.ease()).isEqualByComparingTo("1.96");
    }

    @Test
    void 쉬움계수는_1_3_아래로_내려가지_않는다() {
        var s = Sm2Scheduler.next(0, 0, new BigDecimal("1.40"), GradeResult.WRONG, NOW);
        assertThat(s.ease()).isEqualByComparingTo("1.30");
    }

    @Test
    void 오타는_통과지만_쉬움계수는_조금_줄어든다() {
        var s = Sm2Scheduler.next(0, 0, new BigDecimal("2.50"), GradeResult.TYPO, NOW);
        assertThat(s.repetitions()).isEqualTo(1);
        assertThat(s.ease()).isEqualByComparingTo("2.36");
    }
}
