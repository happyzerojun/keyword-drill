package com.keyworddrill.learn;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 실기 단답형처럼 "핵심 키워드"를 맞혔는지 채점한다.
 * 띄어쓰기·대소문자·기호 차이는 무시하고, 4글자 이상 답은 한 글자 오타까지 TYPO로 본다.
 */
@Component
public class KeywordGrader {

    private static final Pattern IGNORED = Pattern.compile("[\\s\\-_.()·,'\"]");
    private static final int TYPO_MIN_LENGTH = 4;

    public GradeResult grade(String input, List<String> accepted) {
        String in = normalize(input);
        if (in.isEmpty()) return GradeResult.WRONG;
        boolean typo = false;
        for (String a : accepted) {
            String ans = normalize(a);
            if (ans.equals(in)) return GradeResult.CORRECT;
            if (ans.length() >= TYPO_MIN_LENGTH && (editDistanceAtMostOne(ans, in) || isAdjacentSwap(ans, in))) typo = true;
        }
        return typo ? GradeResult.TYPO : GradeResult.WRONG;
    }

    static String normalize(String s) {
        if (s == null) return "";
        String nfc = Normalizer.normalize(s, Normalizer.Form.NFC);
        return IGNORED.matcher(nfc.toLowerCase(Locale.ROOT)).replaceAll("");
    }

    /**
     * 게임 화면이 정답 원문 없이 즉시 판정하도록 정규화한 정답의 SHA-256을 준다.
     * 짧은 답은 사전 대입으로 풀릴 수 있다. 막으려는 것은 "개발자 도구에 정답이 그대로 보이는 것"까지다.
     */
    public static String hash(String answer) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(normalize(answer).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 이웃한 두 글자 순서만 바뀐 경우(singelton ↔ singleton) */
    static boolean isAdjacentSwap(String a, String b) {
        if (a.length() != b.length()) return false;
        int i = 0;
        while (i < a.length() && a.charAt(i) == b.charAt(i)) i++;
        if (i >= a.length() - 1) return false;
        return a.charAt(i) == b.charAt(i + 1) && a.charAt(i + 1) == b.charAt(i)
                && a.substring(i + 2).equals(b.substring(i + 2));
    }

    /** 편집 거리 1 이하인지 O(n)으로 확인 */
    static boolean editDistanceAtMostOne(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 1) return false;
        if (a.length() < b.length()) { String t = a; a = b; b = t; }
        int i = 0, j = 0, diff = 0;
        while (i < a.length() && j < b.length()) {
            if (a.charAt(i) == b.charAt(j)) { i++; j++; continue; }
            if (++diff > 1) return false;
            if (a.length() == b.length()) { i++; j++; } else { i++; }
        }
        return diff + (a.length() - i) <= 1;
    }
}
