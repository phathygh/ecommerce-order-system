package com.example.inventory.messaging;

import com.example.inventory.config.RabbitConfig;
import com.example.inventory.dto.OrderCreatedMessage;
import com.example.inventory.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);

    private final InventoryService inventoryService;

    public OrderCreatedListener(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @RabbitListener(queues = RabbitConfig.ORDER_CREATED_QUEUE)
    public void onOrderCreated(OrderCreatedMessage message) {
        log.info("Received order created: orderId={}, productId={}, quantity={}",
                message.orderId(), message.productId(), message.quantity());
        inventoryService.processOrder(message.orderId(), message.productId(), message.quantity());
    }
}
