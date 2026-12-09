package com.badmintonhub.adapter.in.web.payment;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.payment.port.in.ConfirmPaymentIntentUseCase;
import com.badmintonhub.application.payment.result.PaymentIntentResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/webhooks/payments")
public class MockPaymentWebhookController {

    private final ConfirmPaymentIntentUseCase confirmPaymentIntentUseCase;

    public MockPaymentWebhookController(final ConfirmPaymentIntentUseCase confirmPaymentIntentUseCase) {
        this.confirmPaymentIntentUseCase = confirmPaymentIntentUseCase;
    }

    @PostMapping("/mock")
    public ApiResponse<PaymentIntentController.PaymentIntentResponse> confirmMockPayment(@RequestHeader(name = "X-Webhook-Secret") final String webhookSecret,
                                                                                         @RequestBody final MockPaymentWebhookRequest request) {
        final PaymentIntentResult result = confirmPaymentIntentUseCase.confirmIntent(request.intentId(), webhookSecret);
        return ApiResponse.success(new PaymentIntentController.PaymentIntentResponse(result.id(),
                result.lichdatId(),
                result.amount(),
                result.status().name(),
                result.qrPayload(),
                null,
                result.createdAt(),
                result.confirmedAt()));
    }

    public record MockPaymentWebhookRequest(UUID intentId) {
    }
}
