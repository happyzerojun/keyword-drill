package com.keyworddrill.billing;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "pass_order")
public class PassOrder {
    public enum Status { PENDING, PAID }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String learnerId;
    private String productCode;
    private int amount;
    @Enumerated(EnumType.STRING)
    private Status status;
    private String idempotencyKey;
    private Instant createdAt;
    private Instant paidAt;
    private Instant expiresAt;

    protected PassOrder() {}

    static PassOrder pending(String learnerId, Product p, String key, Instant now) {
        PassOrder o = new PassOrder();
        o.learnerId = learnerId;
        o.productCode = p.name();
        o.amount = p.amount; // 금액은 서버 상품표에서만 정한다(클라이언트 값 무시)
        o.status = Status.PENDING;
        o.idempotencyKey = key;
        o.createdAt = now;
        return o;
    }

    public Long getId() { return id; }
    public String getLearnerId() { return learnerId; }
    public String getProductCode() { return productCode; }
    public int getAmount() { return amount; }
    public Status getStatus() { return status; }
    public Instant getPaidAt() { return paidAt; }
    public Instant getExpiresAt() { return expiresAt; }
}
