package com.keyworddrill.exam;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CardRepository extends JpaRepository<Card, Long> {

    /** 이 학습자가 아직 한 번도 안 푼 카드 */
    @Query("""
            select c from Card c
            where c.topic.id = :topicId
              and not exists (select 1 from ReviewState r where r.learnerId = :learnerId and r.cardId = c.id)
            order by c.id
            """)
    List<Card> findUnseen(@Param("learnerId") String learnerId, @Param("topicId") Long topicId, Pageable pageable);

    long countByTopicId(Long topicId);

    @Query("select c from Card c join fetch c.topic order by c.id")
    List<Card> findAllWithTopic();

    @Query("select c from Card c join fetch c.topic t where t.id = :topicId order by c.id")
    List<Card> findByTopicIdWithTopic(@Param("topicId") Long topicId);
}
