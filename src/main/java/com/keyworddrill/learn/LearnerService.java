package com.keyworddrill.learn;

import com.keyworddrill.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class LearnerService {

    private final LearnerRepository learners;
    private final Clock clock;

    public LearnerService(LearnerRepository learners, Clock clock) {
        this.learners = learners;
        this.clock = clock;
    }

    @Transactional
    public String create() {
        return learners.save(Learner.create(Instant.now(clock))).getId();
    }

    @Transactional(readOnly = true)
    public void require(String learnerId) {
        if (learnerId == null || !learners.existsById(learnerId)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "LEARNER_NOT_FOUND", "학습자 정보가 없습니다. 새로 시작해 주세요.");
        }
    }
}
