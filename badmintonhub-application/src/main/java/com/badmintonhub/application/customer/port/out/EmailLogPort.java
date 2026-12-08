package com.badmintonhub.application.customer.port.out;

import com.badmintonhub.application.customer.result.EmailLogResult;

import java.util.List;

public interface EmailLogPort {

    void record(String eventType, String recipientMasked, String recipientHash, String subject, String status,
                String provider, String providerMessageId, String errorMessage);

    List<EmailLogResult> latest(int limit);
}
