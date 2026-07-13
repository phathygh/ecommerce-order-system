package com.example.order.dto;

public record PurchaseRequestedMessage(Long productId, int quantity) {
}
