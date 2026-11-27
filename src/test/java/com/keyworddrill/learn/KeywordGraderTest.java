package com.keyworddrill.learn;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KeywordGraderTest {

    private final KeywordGrader grader = new KeywordGrader();

    @Test
    void 띄어쓰기_대소문자_기호는_무시한다() {
        assertThat(grader.grade("  SQL-삽입 ", List.of("SQL 삽입"))).isEqualTo(GradeResult.CORRECT);
        assertThat(grader.grade("3 Way Handshake", List.of("3-way handshake"))).isEqualTo(GradeResult.CORRECT);
    }

    @Test
    void 동의어도_정답이다() {
        assertThat(grader.grade("고립성", List.of("격리성", "고립성", "isolation"))).isEqualTo(GradeResult.CORRECT);
        assertThat(grader.grade("Isolation", List.of("격리성", "고립성", "isolation"))).isEqualTo(GradeResult.CORRECT);
    }

    @Test
    void 네_글자_이상은_한_글자_오타를_허용한다() {
        assertThat(grader.grade("경계갑 분석", List.of("경계값 분석"))).isEqualTo(GradeResult.TYPO);
        assertThat(grader.grade("singelton", List.of("singleton"))).isEqualTo(GradeResult.TYPO); // 이웃 글자 순서 바뀜
    }

    @Test
    void 짧은_답은_오타를_허용하지_않는다() {
        assertThat(grader.grade("ARR", List.of("ARP"))).isEqualTo(GradeResult.WRONG);
        assertThat(grader.grade("원자", List.of("원자성"))).isEqualTo(GradeResult.WRONG);
    }

    @Test
    void 빈_입력은_오답이다() {
        assertThat(grader.grade("   ", List.of("원자성"))).isEqualTo(GradeResult.WRONG);
        assertThat(grader.grade(null, List.of("원자성"))).isEqualTo(GradeResult.WRONG);
    }

    @Test
    void 편집거리_계산() {
        assertThat(KeywordGrader.editDistanceAtMostOne("abcd", "abd")).isTrue();
        assertThat(KeywordGrader.editDistanceAtMostOne("abcd", "abxd")).isTrue();
        assertThat(KeywordGrader.editDistanceAtMostOne("abcd", "abcde")).isTrue();
        assertThat(KeywordGrader.editDistanceAtMostOne("abcd", "axyd")).isFalse();
        assertThat(KeywordGrader.editDistanceAtMostOne("abcd", "ab")).isFalse();
        assertThat(KeywordGrader.isAdjacentSwap("abcd", "abdc")).isTrue();
        assertThat(KeywordGrader.isAdjacentSwap("abcd", "dbca")).isFalse();
    }
}
