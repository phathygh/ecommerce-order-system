package com.example.product.messaging;

import com.example.product.config.RabbitConfig;
import com.example.product.dto.PurchaseRequestedMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderPublisher {

    private final RabbitTemplate rabbitTemplate;

    public OrderPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishPurchaseRequested(PurchaseRequestedMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.PURCHASE_REQUESTED_ROUTING_KEY,
                message);
    }
}
