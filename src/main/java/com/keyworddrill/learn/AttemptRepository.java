package com.keyworddrill.learn;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    Optional<Attempt> findByLearnerIdAndClientAttemptId(String learnerId, String clientAttemptId);

    long countByLearnerIdAndCardId(String learnerId, Long cardId);

    long countByLearnerId(String learnerId);

    /** 주제별 [topicId, 전체 시도, 맞힌 시도]. 한 번의 GROUP BY로 가져온다 */
    @Query("""
            select c.topic.id, count(a), sum(case when a.result <> com.keyworddrill.learn.GradeResult.WRONG then 1 else 0 end)
            from Attempt a, Card c
            where a.cardId = c.id and a.learnerId = :learnerId
            group by c.topic.id
            """)
    List<Object[]> topicAccuracy(@Param("learnerId") String learnerId);

    @Query("select count(a) from Attempt a where a.learnerId = :learnerId and a.createdAt >= :since")
    long countSince(@Param("learnerId") String learnerId, @Param("since") Instant since);
}
