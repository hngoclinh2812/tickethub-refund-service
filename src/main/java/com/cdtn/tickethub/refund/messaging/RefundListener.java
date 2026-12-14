package com.cdtn.tickethub.refund.messaging;

import java.util.concurrent.ThreadLocalRandom;

import com.cdtn.tickethub.refund.infra.InstanceInfo;
import com.cdtn.tickethub.refund.messaging.Messages.MoneyRequest;
import com.cdtn.tickethub.refund.messaging.Messages.OrderResult;
import com.cdtn.tickethub.refund.messaging.Messages.ResultType;
import io.awspring.cloud.sqs.annotation.SqsListener;
import io.awspring.cloud.sqs.operations.SqsTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Mô phỏng hoàn tiền: chờ ngẫu nhiên 2-3 giây rồi gửi kết quả về order-results.
 * Không gọi cổng thanh toán thật, không lưu trạng thái. Nếu SQS giao trùng, service
 * chỉ mô phỏng thêm một lần; order service bỏ qua kết quả thứ hai.
 * Ném exception (ví dụ không gửi được kết quả) thì message được giao lại sau
 * visibility timeout; quá maxReceiveCount lần thì vào DLQ.
 */
@Slf4j
@Component
public class RefundListener {

    private final SqsTemplate sqs;
    private final InstanceInfo instance;
    private final String resultsQueue;
    private final long minDelayMs;
    private final long maxDelayMs;
    private final double failRate;

    public RefundListener(SqsTemplate sqs, InstanceInfo instance,
                          @Value("${app.queues.results}") String resultsQueue,
                          @Value("${app.simulate.min-delay-ms}") long minDelayMs,
                          @Value("${app.simulate.max-delay-ms}") long maxDelayMs,
                          @Value("${app.simulate.fail-rate}") double failRate) {
        this.sqs = sqs;
        this.instance = instance;
        this.resultsQueue = resultsQueue;
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
        this.failRate = failRate;
    }

    @SqsListener("${app.queues.requests}")
    public void onMessage(MoneyRequest request) throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Thread.sleep(random.nextLong(minDelayMs, maxDelayMs + 1));
        boolean success = random.nextDouble() >= failRate;

        sqs.send(resultsQueue, new OrderResult(request.orderId(), ResultType.REFUND, success,
                instance.id(), instance.az()));
        log.info("Hoàn tiền đơn {} ({} VND): {}", request.orderId(), request.amount(),
                success ? "thành công" : "thất bại");
    }
}
