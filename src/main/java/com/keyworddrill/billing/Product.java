package com.keyworddrill.billing;

import com.keyworddrill.common.ApiException;
import org.springframework.http.HttpStatus;

import java.time.Duration;

/** 판매 상품. 가격·기간은 검증 전 가정값(PRD 11장) */
public enum Product {
    PRACTICAL_ROUND("정보처리기사 실기 회차 이용권", 4_900, Duration.ofDays(120));

    public final String title;
    public final int amount;
    public final Duration validFor;

    Product(String title, int amount, Duration validFor) {
        this.title = title;
        this.amount = amount;
        this.validFor = validFor;
    }

    static Product parse(String code) {
        try {
            return Product.valueOf(code);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_PRODUCT", "없는 상품입니다: " + code);
        }
    }
}
