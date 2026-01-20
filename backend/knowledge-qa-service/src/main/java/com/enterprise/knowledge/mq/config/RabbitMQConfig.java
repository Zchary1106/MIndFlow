package com.enterprise.knowledge.mq.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration
 * Defines exchanges, queues, and bindings for the messaging system
 * 
 * @author Enterprise AI Team
 */
@Configuration
public class RabbitMQConfig {

    // ==================== Exchange Names ====================
    public static final String EXCHANGE_DOCUMENT = "enterprise.document.exchange";
    public static final String EXCHANGE_TASK = "enterprise.task.exchange";
    public static final String EXCHANGE_NOTIFICATION = "enterprise.notification.exchange";
    public static final String EXCHANGE_DEAD_LETTER = "enterprise.deadletter.exchange";

    // ==================== Queue Names ====================
    public static final String QUEUE_DOCUMENT_PROCESS = "document.process.queue";
    public static final String QUEUE_DOCUMENT_VECTOR = "document.vector.queue";
    public static final String QUEUE_TASK_EXECUTE = "task.execute.queue";
    public static final String QUEUE_TASK_RESULT = "task.result.queue";
    public static final String QUEUE_NOTIFICATION_EMAIL = "notification.email.queue";
    public static final String QUEUE_NOTIFICATION_WEBSOCKET = "notification.websocket.queue";
    public static final String QUEUE_DEAD_LETTER = "dead.letter.queue";

    // ==================== Routing Keys ====================
    public static final String ROUTING_DOCUMENT_PROCESS = "document.process";
    public static final String ROUTING_DOCUMENT_VECTOR = "document.vector";
    public static final String ROUTING_TASK_EXECUTE = "task.execute";
    public static final String ROUTING_TASK_RESULT = "task.result";
    public static final String ROUTING_NOTIFICATION_EMAIL = "notification.email";
    public static final String ROUTING_NOTIFICATION_WEBSOCKET = "notification.websocket";

    // ==================== Message Converter ====================
    
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        // Enable publisher confirms
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                System.err.println("Message send failed: " + cause);
            }
        });
        // Enable publisher returns
        template.setReturnsCallback(returned -> {
            System.err.println("Message returned: " + returned.getMessage());
        });
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        factory.setPrefetchCount(10);
        factory.setConcurrentConsumers(2);
        factory.setMaxConcurrentConsumers(10);
        return factory;
    }

    // ==================== Document Exchange & Queues ====================

    @Bean
    public DirectExchange documentExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE_DOCUMENT)
                .durable(true)
                .build();
    }

    @Bean
    public Queue documentProcessQueue() {
        return QueueBuilder.durable(QUEUE_DOCUMENT_PROCESS)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DEAD_LETTER)
                .withArgument("x-dead-letter-routing-key", "dead.letter")
                .build();
    }

    @Bean
    public Queue documentVectorQueue() {
        return QueueBuilder.durable(QUEUE_DOCUMENT_VECTOR)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DEAD_LETTER)
                .withArgument("x-dead-letter-routing-key", "dead.letter")
                .build();
    }

    @Bean
    public Binding documentProcessBinding() {
        return BindingBuilder.bind(documentProcessQueue())
                .to(documentExchange())
                .with(ROUTING_DOCUMENT_PROCESS);
    }

    @Bean
    public Binding documentVectorBinding() {
        return BindingBuilder.bind(documentVectorQueue())
                .to(documentExchange())
                .with(ROUTING_DOCUMENT_VECTOR);
    }

    // ==================== Task Exchange & Queues ====================

    @Bean
    public DirectExchange taskExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE_TASK)
                .durable(true)
                .build();
    }

    @Bean
    public Queue taskExecuteQueue() {
        return QueueBuilder.durable(QUEUE_TASK_EXECUTE)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DEAD_LETTER)
                .withArgument("x-dead-letter-routing-key", "dead.letter")
                .build();
    }

    @Bean
    public Queue taskResultQueue() {
        return QueueBuilder.durable(QUEUE_TASK_RESULT)
                .build();
    }

    @Bean
    public Binding taskExecuteBinding() {
        return BindingBuilder.bind(taskExecuteQueue())
                .to(taskExchange())
                .with(ROUTING_TASK_EXECUTE);
    }

    @Bean
    public Binding taskResultBinding() {
        return BindingBuilder.bind(taskResultQueue())
                .to(taskExchange())
                .with(ROUTING_TASK_RESULT);
    }

    // ==================== Notification Exchange & Queues ====================

    @Bean
    public TopicExchange notificationExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE_NOTIFICATION)
                .durable(true)
                .build();
    }

    @Bean
    public Queue notificationEmailQueue() {
        return QueueBuilder.durable(QUEUE_NOTIFICATION_EMAIL).build();
    }

    @Bean
    public Queue notificationWebsocketQueue() {
        return QueueBuilder.durable(QUEUE_NOTIFICATION_WEBSOCKET).build();
    }

    @Bean
    public Binding notificationEmailBinding() {
        return BindingBuilder.bind(notificationEmailQueue())
                .to(notificationExchange())
                .with(ROUTING_NOTIFICATION_EMAIL);
    }

    @Bean
    public Binding notificationWebsocketBinding() {
        return BindingBuilder.bind(notificationWebsocketQueue())
                .to(notificationExchange())
                .with(ROUTING_NOTIFICATION_WEBSOCKET);
    }

    // ==================== Dead Letter Exchange & Queue ====================

    @Bean
    public DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE_DEAD_LETTER)
                .durable(true)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(QUEUE_DEAD_LETTER).build();
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with("dead.letter");
    }
}
