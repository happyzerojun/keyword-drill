package com.keyworddrill.billing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PassController {

    private final PassService passes;

    public PassController(PassService passes) {
        this.passes = passes;
    }

    public record ProductView(String code, String title, int amount, long validDays) {}
    public record OrderRequest(
            @NotBlank String productCode,
            @NotBlank @Pattern(regexp = "[0-9a-fA-F-]{36}", message = "UUID 형식이어야 합니다") String idempotencyKey) {}

    @GetMapping("/products")
    public List<ProductView> products() {
        return Arrays.stream(Product.values())
                .map(p -> new ProductView(p.name(), p.title, p.amount, p.validFor.toDays())).toList();
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public PassService.OrderView order(@RequestHeader("X-Learner-Id") String learnerId,
                                       @Valid @RequestBody OrderRequest req) {
        return passes.createOrder(learnerId, req.productCode(), req.idempotencyKey());
    }

    /** 테스트 결제: 실제 청구 없음. billing.mock-enabled=false면 404 */
    @PostMapping("/orders/{orderId}/mock-pay")
    public PassService.OrderView mockPay(@RequestHeader("X-Learner-Id") String learnerId, @PathVariable Long orderId) {
        return passes.mockPay(learnerId, orderId);
    }

    @GetMapping("/me/pass")
    public PassService.PassStatus pass(@RequestHeader("X-Learner-Id") String learnerId) {
        return passes.status(learnerId);
    }
}
