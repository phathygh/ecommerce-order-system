package com.example.product.dto;

public record PurchaseRequestedMessage(Long productId, int quantity) {
}
