package com.cdtn.tickethub.refund.messaging;

import java.util.UUID;

/** Cùng cấu trúc JSON với record bên tickethub-service (order service). */
public final class Messages {

    private Messages() {
    }

    /** Nhận từ queue refunds. */
    public record MoneyRequest(UUID orderId, long amount) {
    }

    public enum ResultType {
        PAYMENT, REFUND
    }

    /** Gửi về queue order-results. */
    public record OrderResult(UUID orderId, ResultType type, boolean success, String instanceId, String az) {
    }
}
