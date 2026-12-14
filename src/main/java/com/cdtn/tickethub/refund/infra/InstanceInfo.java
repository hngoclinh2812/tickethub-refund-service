package com.cdtn.tickethub.refund.infra;

/** Instance (EC2 instance-id hoặc hostname) và AZ đang chạy app. */
public record InstanceInfo(String id, String az) {
}
