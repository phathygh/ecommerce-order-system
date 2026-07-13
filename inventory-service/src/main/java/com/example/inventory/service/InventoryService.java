package com.example.inventory.service;

import com.example.inventory.model.InventoryLog;
import com.example.inventory.repository.InventoryLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryLogRepository repository;
    private final RestTemplate restTemplate;
    private final String productServiceUrl;

    public InventoryService(InventoryLogRepository repository,
                            RestTemplate restTemplate,
                            @Value("${product.service.url}") String productServiceUrl) {
        this.repository = repository;
        this.restTemplate = restTemplate;
        this.productServiceUrl = productServiceUrl;
    }

    public void processOrder(Long orderId, Long productId, int quantity) {
        repository.save(new InventoryLog(orderId, productId, quantity));
        log.info("Logged inventory event: orderId={}, productId={}, quantity={}", orderId, productId, quantity);
        decrementStock(productId, quantity);
        // Order intentionally left PENDING. Publish an "order.completed" message to
        // exchange "ecommerce.exchange" (routing key "order.completed", body {"orderId": N})
        // from the RabbitMQ UI (http://localhost:15672) to complete it manually.
        log.info("Stock processed for orderId={}. Order left PENDING until order.completed is published.", orderId);
    }

    private boolean decrementStock(Long productId, int quantity) {
        String url = productServiceUrl + "/products/" + productId;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> product = restTemplate.getForObject(url, Map.class);
            if (product == null) {
                log.warn("Product {} not found, skipping stock decrement", productId);
                return false;
            }
            int currentStock = ((Number) product.get("stock")).intValue();
            int newStock = Math.max(0, currentStock - quantity);
            product.put("stock", newStock);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            restTemplate.exchange(url, HttpMethod.PUT, new HttpEntity<>(product, headers), Void.class);
            log.info("Decremented stock for product {}: {} -> {}", productId, currentStock, newStock);
            return true;
        } catch (Exception e) {
            log.error("Failed to decrement stock for product {}: {}", productId, e.getMessage());
            return false;
        }
    }
}
