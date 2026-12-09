package com.badmintonhub.adapter.in.web.payment;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.payment.port.in.CreatePaymentIntentUseCase;
import com.badmintonhub.application.payment.port.in.GetPaymentIntentStatusUseCase;
import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.domain.shared.Money;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments/intents")
public class PaymentIntentController {

    private final CreatePaymentIntentUseCase createPaymentIntentUseCase;
    private final GetPaymentIntentStatusUseCase getPaymentIntentStatusUseCase;

    public PaymentIntentController(final CreatePaymentIntentUseCase createPaymentIntentUseCase,
                                   final GetPaymentIntentStatusUseCase getPaymentIntentStatusUseCase) {
        this.createPaymentIntentUseCase = createPaymentIntentUseCase;
        this.getPaymentIntentStatusUseCase = getPaymentIntentStatusUseCase;
    }

    @PostMapping
    public ApiResponse<PaymentIntentResponse> createIntent(@Valid @RequestBody final CreatePaymentIntentRequest request) {
        final PaymentIntentResult result =
                createPaymentIntentUseCase.createIntent(request.lichdatId(), Money.of(request.amount()));
        return ApiResponse.success(toResponse(result));
    }

    @GetMapping("/{intentId}")
    public ApiResponse<PaymentIntentResponse> getIntent(@PathVariable final UUID intentId) {
        return ApiResponse.success(toResponse(getPaymentIntentStatusUseCase.getStatus(intentId)));
    }

    private PaymentIntentResponse toResponse(final PaymentIntentResult result) {
        return new PaymentIntentResponse(result.id(),
                result.lichdatId(),
                result.amount(),
                result.status().name(),
                result.qrPayload(),
                result.webhookSecret(),
                result.createdAt(),
                result.confirmedAt());
    }

    public record CreatePaymentIntentRequest(@NotNull UUID lichdatId, @NotNull @Positive BigDecimal amount) {
    }

    public record PaymentIntentResponse(UUID id, UUID lichdatId, BigDecimal amount, String status, String qrPayload,
                                        String webhookSecret, java.time.LocalDateTime createdAt,
                                        java.time.LocalDateTime confirmedAt) {
    }
}
