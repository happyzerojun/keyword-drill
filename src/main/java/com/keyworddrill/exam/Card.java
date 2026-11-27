package com.keyworddrill.exam;

import jakarta.persistence.*;

import java.util.Arrays;
import java.util.List;

@Entity
public class Card {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    private String prompt;
    private String answer;
    /** 동의어. '|'로 구분 */
    private String aliases;
    private String explanation;
    /** 문제 출처(법령 조항, 공개 자료 URL 등). 직접 작성한 문제는 '자체 작성' */
    private String source;

    protected Card() {}

    public Long getId() { return id; }
    public Topic getTopic() { return topic; }
    public String getPrompt() { return prompt; }
    public String getAnswer() { return answer; }
    public String getExplanation() { return explanation; }
    public String getSource() { return source; }

    public List<String> acceptedAnswers() {
        var list = new java.util.ArrayList<String>();
        list.add(answer);
        if (aliases != null && !aliases.isBlank()) {
            list.addAll(Arrays.stream(aliases.split("\\|")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        }
        return list;
    }
}
