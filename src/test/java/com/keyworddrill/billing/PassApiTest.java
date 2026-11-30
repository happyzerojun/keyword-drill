package com.keyworddrill.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.keyworddrill.learn.MutableClock;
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
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PassApiTest {

    @TestConfiguration
    static class ClockOverride {
        @Bean @Primary
        MutableClock testClock() { return new MutableClock(Instant.parse("2026-12-01T00:00:00Z")); }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired MutableClock clock;
    @Autowired PassOrderRepository orders;

    String learner;
    long lockedTopic;
    long freeTopic;

    @BeforeEach
    void setUp() throws Exception {
        learner = newLearner();
        JsonNode exam = json(mvc.perform(get("/api/exams/IPE_PRACTICAL")).andReturn().getResponse().getContentAsString());
        for (JsonNode t : exam.get("topics")) {
            if (t.get("free").asBoolean()) freeTopic = t.get("id").asLong(); else lockedTopic = t.get("id").asLong();
        }
    }

    @Test
    void 이용권이_없으면_잠긴_주제는_402_전체는_열린_주제만() throws Exception {
        mvc.perform(get("/api/game/cards?topicId=" + lockedTopic).header("X-Learner-Id", learner))
                .andExpect(status().isPaymentRequired()).andExpect(jsonPath("$.code").value("PASS_REQUIRED"));
        mvc.perform(get("/api/topics/" + lockedTopic + "/session").header("X-Learner-Id", learner))
                .andExpect(status().isPaymentRequired());
        mvc.perform(get("/api/game/cards?topicId=" + freeTopic).header("X-Learner-Id", learner)).andExpect(status().isOk());

        int freeOnly = game("mode=RECALL").size();
        buy(learner);
        int all = game("mode=RECALL").size();
        assertThat(freeOnly).isGreaterThan(0).isLessThan(all);
        mvc.perform(get("/api/game/cards?topicId=" + lockedTopic).header("X-Learner-Id", learner)).andExpect(status().isOk());
    }

    @Test
    void 같은_키로_두_번_주문하면_주문은_하나_금액은_서버_상품표() throws Exception {
        String key = UUID.randomUUID().toString();
        JsonNode a = order(learner, key);
        JsonNode b = order(learner, key);
        assertThat(a.get("orderId").asLong()).isEqualTo(b.get("orderId").asLong());
        assertThat(a.get("amount").asInt()).isEqualTo(4900);
        assertThat(a.get("status").asText()).isEqualTo("PENDING");
    }

    @Test
    void 결제를_동시에_여러_번_눌러도_한_번만_승인되고_만료일은_120일() throws Exception {
        long id = order(learner, UUID.randomUUID().toString()).get("orderId").asLong();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch go = new CountDownLatch(1);
        var futures = new java.util.ArrayList<Future<Integer>>();
        for (int i = 0; i < 4; i++) {
            futures.add(pool.submit(() -> {
                go.await();
                return mvc.perform(post("/api/orders/" + id + "/mock-pay").header("X-Learner-Id", learner))
                        .andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        for (var f : futures) assertThat(f.get(10, TimeUnit.SECONDS)).isEqualTo(200);
        pool.shutdown();

        PassOrder o = orders.findById(id).orElseThrow();
        assertThat(o.getStatus()).isEqualTo(PassOrder.Status.PAID);
        assertThat(o.getExpiresAt()).isEqualTo(clock.instant().plus(Duration.ofDays(120)));
    }

    @Test
    void 남의_주문은_결제할_수_없다() throws Exception {
        long id = order(learner, UUID.randomUUID().toString()).get("orderId").asLong();
        String other = newLearner();
        mvc.perform(post("/api/orders/" + id + "/mock-pay").header("X-Learner-Id", other))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        assertThat(orders.findById(id).orElseThrow().getStatus()).isEqualTo(PassOrder.Status.PENDING);
    }

    @Test
    void 만료되면_다시_잠기고_연장_구매는_남은_기간에_이어_붙는다() throws Exception {
        buy(learner);
        mvc.perform(get("/api/me/pass").header("X-Learner-Id", learner)).andExpect(jsonPath("$.active").value(true));

        clock.advance(Duration.ofDays(100));
        buy(learner); // 20일 남았을 때 연장 → 140일
        String exp = json(mvc.perform(get("/api/me/pass").header("X-Learner-Id", learner))
                .andReturn().getResponse().getContentAsString()).get("expiresAt").asText();
        assertThat(Instant.parse(exp)).isEqualTo(clock.instant().plus(Duration.ofDays(140)));

        clock.advance(Duration.ofDays(141));
        mvc.perform(get("/api/me/pass").header("X-Learner-Id", learner)).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/game/cards?topicId=" + lockedTopic).header("X-Learner-Id", learner))
                .andExpect(status().isPaymentRequired());
    }

    @Test
    void 없는_상품은_400() throws Exception {
        mvc.perform(post("/api/orders").header("X-Learner-Id", learner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productCode\":\"FREE_MONEY\",\"idempotencyKey\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UNKNOWN_PRODUCT"));
    }

    private void buy(String who) throws Exception {
        long id = order(who, UUID.randomUUID().toString()).get("orderId").asLong();
        mvc.perform(post("/api/orders/" + id + "/mock-pay").header("X-Learner-Id", who))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
    }

    private JsonNode order(String who, String key) throws Exception {
        return json(mvc.perform(post("/api/orders").header("X-Learner-Id", who).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productCode\":\"PRACTICAL_ROUND\",\"idempotencyKey\":\"" + key + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode game(String q) throws Exception {
        return json(mvc.perform(get("/api/game/cards?" + q).header("X-Learner-Id", learner))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String newLearner() throws Exception {
        return json(mvc.perform(post("/api/learners")).andReturn().getResponse().getContentAsString()).get("learnerId").asText();
    }

    private JsonNode json(String s) throws Exception { return om.readTree(s); }
}
