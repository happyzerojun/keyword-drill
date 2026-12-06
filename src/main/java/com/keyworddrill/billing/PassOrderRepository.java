package com.keyworddrill.billing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface PassOrderRepository extends JpaRepository<PassOrder, Long> {

    Optional<PassOrder> findByLearnerIdAndIdempotencyKey(String learnerId, String idempotencyKey);

    Optional<PassOrder> findByIdAndLearnerId(Long id, String learnerId);

    Optional<PassOrder> findFirstByLearnerIdAndStatusAndExpiresAtAfterOrderByExpiresAtDesc(
            String learnerId, PassOrder.Status status, Instant now);

    /** PENDING일 때만 PAID로. 동시에 두 번 눌러도 한 번만 바뀐다(조건부 UPDATE) */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE PassOrder o SET o.status = 'PAID', o.paidAt = :now, o.expiresAt = :expiresAt " +
           "WHERE o.id = :id AND o.status = 'PENDING'")
    int markPaid(Long id, Instant now, Instant expiresAt);
}
