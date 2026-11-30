package com.keyworddrill.exam;

import com.keyworddrill.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamRepository exams;
    private final TopicRepository topics;
    private final CardRepository cards;

    public ExamController(ExamRepository exams, TopicRepository topics, CardRepository cards) {
        this.exams = exams;
        this.topics = topics;
        this.cards = cards;
    }

    public record TopicResponse(Long id, String name, long cardCount, boolean free) {}
    public record ExamResponse(String code, String name, List<TopicResponse> topics) {}

    @GetMapping("/{code}")
    @Transactional(readOnly = true)
    public ExamResponse get(@PathVariable String code) {
        Exam exam = exams.findByCode(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EXAM_NOT_FOUND", "없는 시험입니다: " + code));
        var list = topics.findByExamIdOrderBySortOrder(exam.getId()).stream()
                .map(t -> new TopicResponse(t.getId(), t.getName(), cards.countByTopicId(t.getId()), t.isFree()))
                .toList();
        return new ExamResponse(exam.getCode(), exam.getName(), list);
    }
}
