package com.example.inventory.dto;

public record OrderCreatedMessage(Long orderId, Long productId, int quantity) {
}
