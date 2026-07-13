package com.example.order.messaging;

import com.example.order.config.RabbitConfig;
import com.example.order.dto.PurchaseRequestedMessage;
import com.example.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PurchaseRequestedListener {

    private static final Logger log = LoggerFactory.getLogger(PurchaseRequestedListener.class);

    private final OrderService orderService;

    public PurchaseRequestedListener(OrderService orderService) {
        this.orderService = orderService;
    }

    @RabbitListener(queues = RabbitConfig.PURCHASE_REQUESTED_QUEUE)
    public void onPurchaseRequested(PurchaseRequestedMessage message) {
        log.info("Received purchase requested: productId={}, quantity={}",
                message.productId(), message.quantity());
        orderService.createFromPurchase(message.productId(), message.quantity());
    }
}
