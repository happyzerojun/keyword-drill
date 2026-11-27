package com.keyworddrill.exam;

import jakarta.persistence.*;

@Entity
public class Exam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private String name;

    protected Exam() {}

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
}
