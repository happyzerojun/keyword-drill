package com.keyworddrill.learn;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReviewStateRepository extends JpaRepository<ReviewState, Long> {

    Optional<ReviewState> findByLearnerIdAndCardId(String learnerId, Long cardId);

    /** 복습 시점이 된 카드. idx_review_due(learner_id, due_at)를 탄다 */
    @Query("""
            select r from ReviewState r, Card c
            where r.cardId = c.id and r.learnerId = :learnerId and c.topic.id = :topicId and r.dueAt <= :now
            order by r.dueAt
            """)
    List<ReviewState> findDue(@Param("learnerId") String learnerId, @Param("topicId") Long topicId,
                              @Param("now") Instant now, Pageable pageable);

    @Query("""
            select r from ReviewState r
            where r.learnerId = :learnerId and r.wrongCount > 0
            order by r.wrongCount desc, r.correctCount asc
            """)
    List<ReviewState> findWeakest(@Param("learnerId") String learnerId, Pageable pageable);
}
