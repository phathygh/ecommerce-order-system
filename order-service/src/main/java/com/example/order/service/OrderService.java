package com.example.order.service;

import com.example.order.dto.OrderCreatedMessage;
import com.example.order.messaging.OrderCreatedPublisher;
import com.example.order.model.Order;
import com.example.order.repository.OrderRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository repository;
    private final OrderCreatedPublisher orderCreatedPublisher;

    public OrderService(OrderRepository repository, OrderCreatedPublisher orderCreatedPublisher) {
        this.repository = repository;
        this.orderCreatedPublisher = orderCreatedPublisher;
    }

    public List<Order> findAll() {
        return repository.findAll();
    }

    public Order findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));
    }

    public Order createFromPurchase(Long productId, int quantity) {
        Order order = new Order(productId, quantity);
        order.setStatus("PENDING");
        Order saved = repository.save(order);
        orderCreatedPublisher.publishOrderCreated(
                new OrderCreatedMessage(saved.getId(), saved.getProductId(), saved.getQuantity()));
        return saved;
    }

    public Order markCompleted(Long orderId) {
        Order order = findById(orderId);
        order.setStatus("COMPLETED");
        return repository.save(order);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }
}
