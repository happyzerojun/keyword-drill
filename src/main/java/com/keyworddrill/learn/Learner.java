package com.keyworddrill.learn;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.Instant;
import java.util.UUID;

@Entity
public class Learner {
    @Id
    private String id;
    private Instant createdAt;

    protected Learner() {}

    public static Learner create(Instant now) {
        Learner l = new Learner();
        l.id = UUID.randomUUID().toString();
        l.createdAt = now;
        return l;
    }

    public String getId() { return id; }
}
