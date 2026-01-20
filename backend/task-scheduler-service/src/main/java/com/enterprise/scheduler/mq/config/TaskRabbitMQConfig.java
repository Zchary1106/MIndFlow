package com.enterprise.scheduler.mq.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration for Task Scheduler Service
 * 
 * @author Enterprise AI Team
 */
@Configuration
public class TaskRabbitMQConfig {

    // ==================== Exchange Names ====================
    public static final String EXCHANGE_TASK = "enterprise.task.exchange";
    public static final String EXCHANGE_NOTIFICATION = "enterprise.notification.exchange";
    public static final String EXCHANGE_WORKFLOW = "enterprise.workflow.exchange";

    // Backward-compatible aliases used by producers/consumers
    public static final String TASK_EXCHANGE = EXCHANGE_TASK;
    public static final String WORKFLOW_EXCHANGE = EXCHANGE_WORKFLOW;

    // ==================== Queue Names ====================
    public static final String QUEUE_TASK_EXECUTE = "task.execute.queue";
    public static final String QUEUE_TASK_RESULT = "task.result.queue";
    public static final String QUEUE_TASK_SCHEDULE = "task.schedule.queue";
    public static final String QUEUE_TASK_NOTIFICATION = "task.notification.queue";
    public static final String QUEUE_DEAD_LETTER = "task.deadletter.queue";
    public static final String QUEUE_WORKFLOW_PROCESS = "workflow.process.queue";
    public static final String QUEUE_WORKFLOW_STEP_COMPLETE = "workflow.step.complete.queue";

    // Backward-compatible aliases used by producers/consumers
    public static final String TASK_EXECUTE_QUEUE = QUEUE_TASK_EXECUTE;
    public static final String TASK_RESULT_QUEUE = QUEUE_TASK_RESULT;
    public static final String TASK_NOTIFICATION_QUEUE = QUEUE_TASK_NOTIFICATION;
    public static final String DEAD_LETTER_QUEUE = QUEUE_DEAD_LETTER;
    public static final String WORKFLOW_PROCESS_QUEUE = QUEUE_WORKFLOW_PROCESS;
    public static final String WORKFLOW_STEP_COMPLETE_QUEUE = QUEUE_WORKFLOW_STEP_COMPLETE;

    // ==================== Routing Keys ====================
    public static final String ROUTING_TASK_EXECUTE = "task.execute";
    public static final String ROUTING_TASK_RESULT = "task.result";
    public static final String ROUTING_TASK_SCHEDULE = "task.schedule";
    public static final String ROUTING_NOTIFICATION_WEBSOCKET = "notification.websocket";
    public static final String ROUTING_TASK_NOTIFICATION = "task.notification";
    public static final String ROUTING_WORKFLOW_PROCESS = "workflow.process";
    public static final String ROUTING_WORKFLOW_STEP_COMPLETE = "workflow.step.complete";

    // Backward-compatible aliases used by producers/consumers
    public static final String TASK_EXECUTE_ROUTING_KEY = ROUTING_TASK_EXECUTE;
    public static final String TASK_RESULT_ROUTING_KEY = ROUTING_TASK_RESULT;
    public static final String TASK_NOTIFICATION_ROUTING_KEY = ROUTING_TASK_NOTIFICATION;
    public static final String WORKFLOW_PROCESS_ROUTING_KEY = ROUTING_WORKFLOW_PROCESS;
    public static final String WORKFLOW_STEP_COMPLETE_ROUTING_KEY = ROUTING_WORKFLOW_STEP_COMPLETE;

    // ==================== Message Converter ====================
    
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                System.err.println("Task message send failed: " + cause);
            }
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
        factory.setPrefetchCount(5);
        factory.setConcurrentConsumers(2);
        factory.setMaxConcurrentConsumers(5);
        return factory;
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
        return QueueBuilder.durable(QUEUE_TASK_EXECUTE).build();
    }

    @Bean
    public Queue taskResultQueue() {
        return QueueBuilder.durable(QUEUE_TASK_RESULT).build();
    }

    @Bean
    public Queue taskScheduleQueue() {
        return QueueBuilder.durable(QUEUE_TASK_SCHEDULE).build();
    }

    @Bean
    public Queue taskNotificationQueue() {
        return QueueBuilder.durable(QUEUE_TASK_NOTIFICATION).build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(QUEUE_DEAD_LETTER).build();
    }

    @Bean
    public Queue workflowProcessQueue() {
        return QueueBuilder.durable(QUEUE_WORKFLOW_PROCESS).build();
    }

    @Bean
    public Queue workflowStepCompleteQueue() {
        return QueueBuilder.durable(QUEUE_WORKFLOW_STEP_COMPLETE).build();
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

    @Bean
    public Binding taskScheduleBinding() {
        return BindingBuilder.bind(taskScheduleQueue())
                .to(taskExchange())
                .with(ROUTING_TASK_SCHEDULE);
    }

    @Bean
    public Binding taskNotificationBinding() {
        return BindingBuilder.bind(taskNotificationQueue())
                .to(taskExchange())
                .with(ROUTING_TASK_NOTIFICATION);
    }

    // ==================== Notification Exchange ====================

    @Bean
    public TopicExchange notificationExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE_NOTIFICATION)
                .durable(true)
                .build();
    }

    // ==================== Workflow Exchange & Bindings ====================

    @Bean
    public TopicExchange workflowExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE_WORKFLOW)
                .durable(true)
                .build();
    }

    @Bean
    public Binding workflowProcessBinding() {
        return BindingBuilder.bind(workflowProcessQueue())
                .to(workflowExchange())
                .with(ROUTING_WORKFLOW_PROCESS);
    }

    @Bean
    public Binding workflowStepCompleteBinding() {
        return BindingBuilder.bind(workflowStepCompleteQueue())
                .to(workflowExchange())
                .with(ROUTING_WORKFLOW_STEP_COMPLETE);
    }
}
