package com.demo.order;

public record CancelRequest(Long memberId, String reason) {
}
