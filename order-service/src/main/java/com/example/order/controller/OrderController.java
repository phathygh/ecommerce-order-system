package com.example.order.controller;

import com.example.order.dto.OrderCompletedMessage;
import com.example.order.messaging.OrderCompletedPublisher;
import com.example.order.model.Order;
import com.example.order.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/orders")
@CrossOrigin(origins = "*")
public class OrderController {

    private final OrderService service;
    private final OrderCompletedPublisher orderCompletedPublisher;

    public OrderController(OrderService service, OrderCompletedPublisher orderCompletedPublisher) {
        this.service = service;
        this.orderCompletedPublisher = orderCompletedPublisher;
    }

    @GetMapping
    public List<Order> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Order getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<String> complete(@PathVariable Long id) {
        // Confirm existence first, then publish order.completed to RabbitMQ.
        // The OrderCompletedListener consumes it and flips the status to COMPLETED.
        service.findById(id);
        orderCompletedPublisher.publishOrderCompleted(new OrderCompletedMessage(id));
        return ResponseEntity.accepted().body("Completion requested for order " + id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
