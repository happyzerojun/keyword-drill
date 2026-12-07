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
    @Autowired com.keyworddrill.exam.CardRepository cards;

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
        runConcurrently(10, i -> answerFacade.answer(learner, cardId, attemptId, "원자성", PlayMode.RECALL));
        assertThat(attempts.countByLearnerIdAndCardId(learner, cardId)).isEqualTo(1);
        var state = reviewStates.findByLearnerIdAndCardId(learner, cardId).orElseThrow();
        assertThat(state.getCorrectCount()).isEqualTo(1);
    }

    @Test
    void 같은_카드에_서로_다른_제출_10건이_동시에_와도_갱신이_사라지지_않는다() throws Exception {
        long cardId = 2L;
        List<Throwable> failures = runConcurrently(10, i -> answerFacade.answer(learner, cardId, UUID.randomUUID().toString(), "일관성", PlayMode.RECALL));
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

    @Test
    void 받아쓰기로_맞히면_기록만_남고_복습_일정은_안_생긴다() throws Exception {
        String attemptId = UUID.randomUUID().toString();
        answer(1L, attemptId, "원자성", "DICTATION")
                .andExpect(jsonPath("$.result").value("CORRECT"))
                .andExpect(jsonPath("$.nextDueAt").doesNotExist());
        assertThat(attempts.countByLearnerIdAndCardId(learner, 1L)).isEqualTo(1);
        assertThat(reviewStates.findByLearnerIdAndCardId(learner, 1L)).isEmpty();
        // 상태가 없어도 재전송은 처음 결과를 돌려준다(예전엔 여기서 500)
        answer(1L, attemptId, "원자성", "DICTATION").andExpect(jsonPath("$.replayed").value(true));
    }

    @Test
    void 받아쓰기에서_놓친_키워드는_10분_뒤_게임_풀_맨_앞에_복습으로_온다() throws Exception {
        answer(2L, UUID.randomUUID().toString(), "", "DICTATION").andExpect(jsonPath("$.result").value("WRONG"));
        clock.advance(Duration.ofMinutes(11));
        JsonNode pool = game("topicId=1&mode=DICTATION");
        assertThat(pool.get(0).get("cardId").asLong()).isEqualTo(2L);
        assertThat(pool.get(0).get("review").asBoolean()).isTrue();
    }

    @Test
    void 게임_풀은_떠올리기_모드에서_정답_원문을_주지_않고_해시만_준다() throws Exception {
        buyPass();
        JsonNode recall = game("mode=RECALL");
        assertThat(recall.size()).isEqualTo((int) cards.count());
        assertThat(recall.get(0).get("keyword").isNull()).isTrue();
        JsonNode atom = game("topicId=1&mode=RECALL").findParents("cardId").stream()
                .filter(n -> n.get("cardId").asLong() == 1L).findFirst().orElseThrow();
        // 브라우저는 입력을 같은 규칙으로 정규화해 이 값과 비교한다
        assertThat(atom.get("answerHashes").get(0).asText()).isEqualTo(KeywordGrader.hash(" 원 자 성 "));

        JsonNode dictation = game("topicId=1&mode=DICTATION");
        assertThat(dictation.get(0).get("keyword").asText()).isNotBlank();
        mvc.perform(get("/api/game/cards?mode=HARD").header("X-Learner-Id", learner))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_MODE"));
    }

    @Test
    void 정답률은_떠올리기만_센다() throws Exception {
        answer(1L, UUID.randomUUID().toString(), "원자성", "DICTATION");
        answer(2L, UUID.randomUUID().toString(), "틀린답", "RECALL");
        mvc.perform(get("/api/me/stats").header("X-Learner-Id", learner))
                .andExpect(jsonPath("$.totalAttempts").value(2))
                .andExpect(jsonPath("$.topics[0].attempts").value(1))
                .andExpect(jsonPath("$.topics[0].accuracyPercent").value(0));
    }

    @Test
    void 서로_다른_카드끼리_정답_해시가_겹치지_않는다() throws Exception {
        // 겹치면 게임에서 한 번 입력으로 엉뚱한 카드가 잡힌다
        buyPass();
        JsonNode all = game("mode=RECALL");
        java.util.Map<String, Long> owner = new java.util.HashMap<>();
        for (JsonNode c : all) {
            for (JsonNode h : c.get("answerHashes")) {
                Long prev = owner.putIfAbsent(h.asText(), c.get("cardId").asLong());
                assertThat(prev).as("card %s and %s", prev, c.get("cardId")).isNull();
            }
        }
        assertThat(all.size()).isGreaterThanOrEqualTo(397);
    }

    @Test
    void 모든_카드에_출처가_있고_법령_문제는_조항까지_적는다() throws Exception {
        buyPass();
        JsonNode all = game("mode=RECALL");
        int law = 0, standard = 0;
        java.util.Set<String> items = new java.util.TreeSet<>();
        java.util.regex.Pattern item = java.util.regex.Pattern.compile("출제기준\\(2027~2029\\) (\\d+)\\. ");
        for (JsonNode c : all) {
            String src = c.get("source").asText();
            assertThat(src).as("card %s", c.get("cardId")).isNotBlank();
            if (src.startsWith("자체 작성 · 정보처리기사 실기 출제기준")) {
                java.util.regex.Matcher m = item.matcher(src);
                assertThat(m.find()).as("출제기준 항목 번호: %s", src).isTrue();
                items.add(m.group(1));
                standard++;
            } else if (!src.equals("자체 작성")) {
                assertThat(src).contains("제2조").contains("국가법령정보센터");
                assertThat(c.get("prompt").asText()).startsWith("[");
                law++;
            }
        }
        assertThat(law).isEqualTo(51);
        assertThat(standard).isEqualTo(97);
        // 기존 카드가 0개였던 통합 구현(3)·인터페이스 구현(5)·프로그래밍 언어 활용(10)이 채워졌는지
        assertThat(items).contains("3", "5", "10");
    }

    private void buyPass() throws Exception {
        String body = mvc.perform(post("/api/orders").header("X-Learner-Id", learner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productCode\":\"PRACTICAL_ROUND\",\"idempotencyKey\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = om.readTree(body).get("orderId").asLong();
        mvc.perform(post("/api/orders/" + id + "/mock-pay").header("X-Learner-Id", learner)).andExpect(status().isOk());
    }

    private JsonNode game(String query) throws Exception {
        String body = mvc.perform(get("/api/game/cards?" + query).header("X-Learner-Id", learner))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return om.readTree(body);
    }

    private JsonNode session(long topicId, int size) throws Exception {
        String body = mvc.perform(get("/api/topics/" + topicId + "/session?size=" + size).header("X-Learner-Id", learner))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return om.readTree(body);
    }

    private org.springframework.test.web.servlet.ResultActions answer(long cardId, String attemptId, String input) throws Exception {
        return answer(cardId, attemptId, input, null);
    }

    private org.springframework.test.web.servlet.ResultActions answer(long cardId, String attemptId, String input, String mode) throws Exception {
        return mvc.perform(post("/api/cards/" + cardId + "/answers").header("X-Learner-Id", learner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(new LearnController.AnswerRequest(attemptId, input, mode))))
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
