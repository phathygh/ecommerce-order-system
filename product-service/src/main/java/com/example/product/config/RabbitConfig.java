package com.example.product.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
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

    @Bean
    public TopicExchange ecommerceExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue purchaseRequestedQueue() {
        return new Queue(PURCHASE_REQUESTED_QUEUE, true);
    }

    @Bean
    public Binding purchaseRequestedBinding(Queue purchaseRequestedQueue, TopicExchange ecommerceExchange) {
        return BindingBuilder.bind(purchaseRequestedQueue)
                .to(ecommerceExchange)
                .with(PURCHASE_REQUESTED_ROUTING_KEY);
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
