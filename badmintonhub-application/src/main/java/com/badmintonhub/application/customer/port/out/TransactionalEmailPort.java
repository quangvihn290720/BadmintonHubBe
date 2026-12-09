package com.badmintonhub.application.customer.port.out;

/**
 * Gửi email giao dịch tới một người nhận cụ thể (xác thực tài khoản, xác nhận đặt sân).
 */
public interface TransactionalEmailPort {

    record SendResult(String status, String provider, String messageId, String error) {

        public static SendResult sent(final String provider, final String messageId) {
            return new SendResult("SENT", provider, messageId, null);
        }

        public static SendResult failed(final String provider, final String error) {
            return new SendResult("FAILED", provider, null, error);
        }

        public static SendResult skipped(final String provider, final String reason) {
            return new SendResult("SKIPPED", provider, null, reason);
        }
    }

    SendResult send(String to, String subject, String html);
}
