package com.keyworddrill.learn;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LearnApiTest {

    @TestConfiguration
    static class ClockOverride {
        @Bean @Primary
        MutableClock testClock() { return new MutableClock(Instant.parse("2026-11-27T00:00:00Z")); }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired MutableClock clock;
    @Autowired AttemptRepository attempts;
    @Autowired ReviewStateRepository reviewStates;
    @Autowired AnswerFacade answerFacade;

    String learner;

    @BeforeEach
    void newLearner() throws Exception {
        String body = mvc.perform(post("/api/learners")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        learner = om.readTree(body).get("learnerId").asText();
    }

    @Test
    void 학습자_헤더가_없으면_401() throws Exception {
        mvc.perform(get("/api/topics/1/session")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LEARNER_REQUIRED"));
        mvc.perform(get("/api/topics/1/session").header("X-Learner-Id", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("LEARNER_NOT_FOUND"));
    }

    @Test
    void 세션은_정답을_내려주지_않는다() throws Exception {
        mvc.perform(get("/api/topics/1/session?size=5").header("X-Learner-Id", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].answer").doesNotExist())
                .andExpect(jsonPath("$[0].review").value(false));
    }

    @Test
    void 틀린_카드는_10분_뒤_세션_맨_앞에_복습으로_나온다() throws Exception {
        JsonNode first = session(1, 3).get(0);
        long cardId = first.get("cardId").asLong();
        answer(cardId, UUID.randomUUID().toString(), "모르겠음").andExpect(jsonPath("$.result").value("WRONG"));

        // 바로는 복습 대상이 아니고, 안 푼 새 카드만 나온다
        assertThat(session(1, 3).findValues("cardId").stream().map(JsonNode::asLong)).doesNotContain(cardId);

        clock.advance(Duration.ofMinutes(11));
        JsonNode after = session(1, 3);
        assertThat(after.get(0).get("cardId").asLong()).isEqualTo(cardId);
        assertThat(after.get(0).get("review").asBoolean()).isTrue();
    }

    @Test
    void 같은_제출id를_두_번_보내면_한_번만_반영된다() throws Exception {
        String attemptId = UUID.randomUUID().toString();
        long cardId = session(1, 1).get(0).get("cardId").asLong();
        answer(cardId, attemptId, "원자성").andExpect(jsonPath("$.replayed").value(false));
        answer(cardId, attemptId, "원자성").andExpect(jsonPath("$.replayed").value(true));
        assertThat(attempts.countByLearnerIdAndCardId(learner, cardId)).isEqualTo(1);
    }

    @Test
    void 같은_제출이_동시에_10번_와도_기록은_1건() throws Exception {
        long cardId = 1L;
        String attemptId = UUID.randomUUID().toString();
        runConcurrently(10, i -> answerFacade.answer(learner, cardId, attemptId, "원자성"));
        assertThat(attempts.countByLearnerIdAndCardId(learner, cardId)).isEqualTo(1);
        var state = reviewStates.findByLearnerIdAndCardId(learner, cardId).orElseThrow();
        assertThat(state.getCorrectCount()).isEqualTo(1);
    }

    @Test
    void 같은_카드에_서로_다른_제출_10건이_동시에_와도_갱신이_사라지지_않는다() throws Exception {
        long cardId = 2L;
        List<Throwable> failures = runConcurrently(10, i -> answerFacade.answer(learner, cardId, UUID.randomUUID().toString(), "일관성"));
        long recorded = attempts.countByLearnerIdAndCardId(learner, cardId);
        var state = reviewStates.findByLearnerIdAndCardId(learner, cardId).orElseThrow();
        // 재시도 한도를 넘긴 요청은 409로 실패할 수 있다. 성공한 만큼은 정확히 반영돼야 한다
        assertThat(recorded).isEqualTo(10 - failures.size());
        assertThat(state.getCorrectCount()).isEqualTo((int) recorded);
    }

    @Test
    void 통계는_주제별_정답률과_약한_카드를_준다() throws Exception {
        answer(1L, UUID.randomUUID().toString(), "원자성");
        answer(2L, UUID.randomUUID().toString(), "틀린답");
        mvc.perform(get("/api/me/stats").header("X-Learner-Id", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAttempts").value(2))
                .andExpect(jsonPath("$.topics[0].accuracyPercent").value(50))
                .andExpect(jsonPath("$.weakest[0].answer").value("일관성"));
    }

    private JsonNode session(long topicId, int size) throws Exception {
        String body = mvc.perform(get("/api/topics/" + topicId + "/session?size=" + size).header("X-Learner-Id", learner))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return om.readTree(body);
    }

    private org.springframework.test.web.servlet.ResultActions answer(long cardId, String attemptId, String input) throws Exception {
        return mvc.perform(post("/api/cards/" + cardId + "/answers").header("X-Learner-Id", learner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(new LearnController.AnswerRequest(attemptId, input))))
                .andExpect(status().isOk());
    }

    interface Task { void run(int i) throws Exception; }

    private List<Throwable> runConcurrently(int n, Task task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch ready = new CountDownLatch(n), go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int idx = i;
            futures.add(pool.submit(() -> { ready.countDown(); go.await(); task.run(idx); return null; }));
        }
        ready.await();
        go.countDown();
        List<Throwable> failures = new ArrayList<>();
        for (Future<?> f : futures) {
            try { f.get(30, TimeUnit.SECONDS); } catch (ExecutionException e) { failures.add(e.getCause()); }
        }
        pool.shutdown();
        return failures;
    }
}
