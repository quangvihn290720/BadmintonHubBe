package com.badmintonhub.config;

import com.badmintonhub.application.payment.port.in.ConfirmPaymentIntentUseCase;
import com.badmintonhub.application.payment.port.in.CreatePaymentIntentUseCase;
import com.badmintonhub.application.payment.port.in.GetPaymentIntentStatusUseCase;
import com.badmintonhub.application.payment.service.PaymentApplicationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

@Configuration
class PaymentApplicationConfiguration {

    @Bean
    PaymentApplicationService paymentApplicationService(
            final com.badmintonhub.application.payment.port.out.PaymentGatewayPort paymentGatewayPort
    ) {
        return new PaymentApplicationService(paymentGatewayPort);
    }

    @Bean
    @Primary
    CreatePaymentIntentUseCase createPaymentIntentUseCase(final PaymentApplicationService service) {
        return new TransactionalCreatePaymentIntentUseCase(service);
    }

    @Bean
    @Primary
    GetPaymentIntentStatusUseCase getPaymentIntentStatusUseCase(final PaymentApplicationService service) {
        return new TransactionalGetPaymentIntentStatusUseCase(service);
    }

    @Bean
    @Primary
    ConfirmPaymentIntentUseCase confirmPaymentIntentUseCase(final PaymentApplicationService service) {
        return new TransactionalConfirmPaymentIntentUseCase(service);
    }

    public static class TransactionalCreatePaymentIntentUseCase implements CreatePaymentIntentUseCase {

        private final CreatePaymentIntentUseCase delegate;

        TransactionalCreatePaymentIntentUseCase(final CreatePaymentIntentUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public com.badmintonhub.application.payment.result.PaymentIntentResult createIntent(
                final java.util.UUID lichdatId,
                final com.badmintonhub.domain.shared.Money amount) {
            return delegate.createIntent(lichdatId, amount);
        }
    }

    public static class TransactionalGetPaymentIntentStatusUseCase implements GetPaymentIntentStatusUseCase {

        private final GetPaymentIntentStatusUseCase delegate;

        TransactionalGetPaymentIntentStatusUseCase(final GetPaymentIntentStatusUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public com.badmintonhub.application.payment.result.PaymentIntentResult getStatus(final java.util.UUID intentId) {
            return delegate.getStatus(intentId);
        }
    }

    public static class TransactionalConfirmPaymentIntentUseCase implements ConfirmPaymentIntentUseCase {

        private final ConfirmPaymentIntentUseCase delegate;

        TransactionalConfirmPaymentIntentUseCase(final ConfirmPaymentIntentUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public com.badmintonhub.application.payment.result.PaymentIntentResult confirmIntent(
                final java.util.UUID intentId,
                final String webhookSecret) {
            return delegate.confirmIntent(intentId, webhookSecret);
        }
    }
}
