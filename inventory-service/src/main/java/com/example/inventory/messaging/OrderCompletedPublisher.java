package com.example.inventory.messaging;

import com.example.inventory.config.RabbitConfig;
import com.example.inventory.dto.OrderCompletedMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderCompletedPublisher {

    private final RabbitTemplate rabbitTemplate;

    public OrderCompletedPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishOrderCompleted(OrderCompletedMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.EXCHANGE,
                RabbitConfig.ORDER_COMPLETED_ROUTING_KEY,
                message);
    }
}
