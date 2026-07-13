package com.example.order.dto;

public record OrderCreatedMessage(Long orderId, Long productId, int quantity) {
}
