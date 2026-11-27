package com.keyworddrill.learn;

/** 채점 결과. TYPO는 한 글자 오타로, 맞은 것으로 치되 복습 간격을 덜 늘린다. */
public enum GradeResult {
    CORRECT(5), TYPO(3), WRONG(1);

    /** SM-2 품질 점수(0~5) */
    private final int quality;

    GradeResult(int quality) { this.quality = quality; }

    public int quality() { return quality; }
    public boolean passed() { return this != WRONG; }
}
