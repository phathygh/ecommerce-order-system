package com.example.order.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "ecommerce.exchange";
    public static final String PURCHASE_REQUESTED_QUEUE = "purchase.requested";
    public static final String PURCHASE_REQUESTED_ROUTING_KEY = "purchase.requested";
    public static final String ORDER_CREATED_QUEUE = "order.created";
    public static final String ORDER_CREATED_ROUTING_KEY = "order.created";
    public static final String ORDER_COMPLETED_QUEUE = "order.completed";
    public static final String ORDER_COMPLETED_ROUTING_KEY = "order.completed";

    @Bean
    public TopicExchange ecommerceExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue purchaseRequestedQueue() {
        return new Queue(PURCHASE_REQUESTED_QUEUE, true);
    }

    @Bean
    public Queue orderCreatedQueue() {
        return new Queue(ORDER_CREATED_QUEUE, true);
    }

    @Bean
    public Queue orderCompletedQueue() {
        return new Queue(ORDER_COMPLETED_QUEUE, true);
    }

    @Bean
    public Binding purchaseRequestedBinding(Queue purchaseRequestedQueue, TopicExchange ecommerceExchange) {
        return BindingBuilder.bind(purchaseRequestedQueue)
                .to(ecommerceExchange)
                .with(PURCHASE_REQUESTED_ROUTING_KEY);
    }

    @Bean
    public Binding orderCreatedBinding(Queue orderCreatedQueue, TopicExchange ecommerceExchange) {
        return BindingBuilder.bind(orderCreatedQueue)
                .to(ecommerceExchange)
                .with(ORDER_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding orderCompletedBinding(Queue orderCompletedQueue, TopicExchange ecommerceExchange) {
        return BindingBuilder.bind(orderCompletedQueue)
                .to(ecommerceExchange)
                .with(ORDER_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
