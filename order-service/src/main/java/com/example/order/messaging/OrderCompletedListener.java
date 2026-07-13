package com.example.order.messaging;

import com.example.order.config.RabbitConfig;
import com.example.order.dto.OrderCompletedMessage;
import com.example.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCompletedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCompletedListener.class);

    private final OrderService orderService;

    public OrderCompletedListener(OrderService orderService) {
        this.orderService = orderService;
    }

    @RabbitListener(queues = RabbitConfig.ORDER_COMPLETED_QUEUE)
    public void onOrderCompleted(OrderCompletedMessage message) {
        log.info("Received order completed: orderId={}", message.orderId());
        orderService.markCompleted(message.orderId());
    }
}
