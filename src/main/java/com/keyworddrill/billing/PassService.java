package com.keyworddrill.billing;

import com.keyworddrill.common.ApiException;
import com.keyworddrill.exam.Topic;
import com.keyworddrill.learn.LearnerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * 이용권 주문과 권한 확인. 결제는 목업: PG 연동 없이 mockPay가 승인 콜백 역할을 한다.
 * 실제 PG로 바꿀 때는 mockPay 자리에 "PG 승인 확인 → markPaid"를 넣는다.
 */
@Service
public class PassService {

    public record OrderView(Long orderId, String productCode, String title, int amount, String status,
                            Instant expiresAt) {}
    public record PassStatus(boolean active, Instant expiresAt) {}

    private final PassOrderRepository orders;
    private final LearnerService learners;
    private final Clock clock;
    private final boolean mockEnabled;

    public PassService(PassOrderRepository orders, LearnerService learners, Clock clock,
                       @Value("${billing.mock-enabled:true}") boolean mockEnabled) {
        this.orders = orders;
        this.learners = learners;
        this.clock = clock;
        this.mockEnabled = mockEnabled;
    }

    @Transactional
    public OrderView createOrder(String learnerId, String productCode, String idempotencyKey) {
        learners.require(learnerId);
        Product p = Product.parse(productCode);
        var existing = orders.findByLearnerIdAndIdempotencyKey(learnerId, idempotencyKey);
        if (existing.isPresent()) return view(existing.get());
        try {
            return view(orders.saveAndFlush(PassOrder.pending(learnerId, p, idempotencyKey, Instant.now(clock))));
        } catch (DataIntegrityViolationException race) {
            // 같은 키로 동시에 들어온 요청이 먼저 저장했다. 이 트랜잭션은 롤백되고 클라이언트가 재조회한다
            throw new ApiException(HttpStatus.CONFLICT, "ORDER_IN_PROGRESS", "주문을 처리 중입니다. 잠시 후 다시 시도해 주세요.");
        }
    }

    @Transactional
    public OrderView mockPay(String learnerId, Long orderId) {
        if (!mockEnabled) throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "없는 기능입니다.");
        learners.require(learnerId);
        // 남의 주문 id를 넣어도 404(존재 여부도 숨김)
        PassOrder o = orders.findByIdAndLearnerId(orderId, learnerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "주문이 없습니다."));
        if (o.getStatus() == PassOrder.Status.PENDING) {
            Instant now = Instant.now(clock);
            Product p = Product.valueOf(o.getProductCode());
            Instant base = orders.findFirstByLearnerIdAndStatusAndExpiresAtAfterOrderByExpiresAtDesc(
                    learnerId, PassOrder.Status.PAID, now).map(PassOrder::getExpiresAt).orElse(now);
            orders.markPaid(o.getId(), now, base.plus(p.validFor)); // 남은 기간이 있으면 이어 붙인다
        }
        return view(orders.findById(orderId).orElseThrow());
    }

    @Transactional(readOnly = true)
    public PassStatus status(String learnerId) {
        learners.require(learnerId);
        return orders.findFirstByLearnerIdAndStatusAndExpiresAtAfterOrderByExpiresAtDesc(
                        learnerId, PassOrder.Status.PAID, Instant.now(clock))
                .map(o -> new PassStatus(true, o.getExpiresAt()))
                .orElse(new PassStatus(false, null));
    }

    public boolean hasActivePass(String learnerId) {
        return orders.findFirstByLearnerIdAndStatusAndExpiresAtAfterOrderByExpiresAtDesc(
                learnerId, PassOrder.Status.PAID, Instant.now(clock)).isPresent();
    }

    public void requireAccess(String learnerId, Topic topic) {
        if (!topic.isFree() && !hasActivePass(learnerId)) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "PASS_REQUIRED",
                    "'" + topic.getName() + "' 주제는 이용권이 필요합니다.");
        }
    }

    private static OrderView view(PassOrder o) {
        return new OrderView(o.getId(), o.getProductCode(), Product.valueOf(o.getProductCode()).title,
                o.getAmount(), o.getStatus().name(), o.getExpiresAt());
    }
}
