package com.keyworddrill.exam;

import jakarta.persistence.*;

@Entity
public class Topic {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    private String name;
    private int sortOrder;
    /** 이용권 없이 열리는 주제 */
    @Column(name = "is_free")
    private boolean free;

    protected Topic() {}

    public Long getId() { return id; }
    public Exam getExam() { return exam; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
    public boolean isFree() { return free; }
}
