package com.keyworddrill.learn;

/**
 * RECALL: 설명을 보고 키워드를 떠올려 쓴다. 복습 일정(SM-2)에 반영한다.
 * DICTATION: 키워드를 보고 그대로 받아쓴다. 보고 쓰는 것이라 맞혀도 "기억했다"는 증거가 아니므로
 *            일정은 늘리지 않고, 놓친 경우만 10분 뒤 복습으로 잡는다.
 */
public enum PlayMode {
    RECALL, DICTATION;

    public static PlayMode parse(String s) {
        if (s == null || s.isBlank()) return RECALL;
        try {
            return PlayMode.valueOf(s.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new com.keyworddrill.common.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "INVALID_MODE", "mode는 RECALL 또는 DICTATION입니다.");
        }
    }
}
