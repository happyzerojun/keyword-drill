package com.keyworddrill.learn;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class LearnController {

    private final LearnerService learners;
    private final SessionService sessions;
    private final AnswerFacade answers;
    private final StatsService stats;
    private final GameService games;

    public LearnController(LearnerService learners, SessionService sessions, AnswerFacade answers, StatsService stats,
                           GameService games) {
        this.games = games;
        this.learners = learners;
        this.sessions = sessions;
        this.answers = answers;
        this.stats = stats;
    }

    public record LearnerResponse(String learnerId) {}

    public record AnswerRequest(
            @NotBlank @Pattern(regexp = "[0-9a-fA-F-]{36}", message = "UUID 형식이어야 합니다") String clientAttemptId,
            @Size(max = 200) String input,
            @Pattern(regexp = "(?i)RECALL|DICTATION", message = "RECALL 또는 DICTATION") String mode) {}

    @PostMapping("/learners")
    @ResponseStatus(HttpStatus.CREATED)
    public LearnerResponse createLearner() {
        return new LearnerResponse(learners.create());
    }

    @GetMapping("/topics/{topicId}/session")
    public List<SessionService.SessionCard> session(@RequestHeader("X-Learner-Id") String learnerId,
                                                    @PathVariable Long topicId,
                                                    @RequestParam(defaultValue = "10") int size) {
        return sessions.next(learnerId, topicId, size);
    }

    @PostMapping("/cards/{cardId}/answers")
    public AnswerResult answer(@RequestHeader("X-Learner-Id") String learnerId,
                               @PathVariable Long cardId,
                               @Valid @RequestBody AnswerRequest req) {
        return answers.answer(learnerId, cardId, req.clientAttemptId(), req.input() == null ? "" : req.input(),
                PlayMode.parse(req.mode()));
    }

    /** 떨어지는 키워드 게임용 카드 풀. topicId가 없으면 시험 전체 */
    @GetMapping("/game/cards")
    public List<GameService.GameCard> gameCards(@RequestHeader("X-Learner-Id") String learnerId,
                                                @RequestParam(required = false) Long topicId,
                                                @RequestParam(defaultValue = "DICTATION") String mode) {
        return games.cards(learnerId, topicId, PlayMode.parse(mode));
    }

    @GetMapping("/me/stats")
    public StatsService.Stats stats(@RequestHeader("X-Learner-Id") String learnerId) {
        return stats.of(learnerId);
    }
}
