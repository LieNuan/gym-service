package com.blog.gymserver.config;

import com.blog.constant.RabbitMQConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置：预约成功通知的交换机、队列、死信队列与 JSON 消息转换
 */
@Configuration
public class RabbitMQConfig {

    /** 预约业务交换机 */
    @Bean
    public DirectExchange bookingExchange() {
        return new DirectExchange(RabbitMQConstant.BOOKING_EXCHANGE, true, false);
    }

    /** 预约成功通知队列，消费失败的消息转入死信交换机 */
    @Bean
    public Queue bookingNotifyQueue() {
        return QueueBuilder.durable(RabbitMQConstant.BOOKING_NOTIFY_QUEUE)
                .deadLetterExchange(RabbitMQConstant.BOOKING_DLX_EXCHANGE)
                .deadLetterRoutingKey(RabbitMQConstant.BOOKING_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding bookingNotifyBinding() {
        return BindingBuilder.bind(bookingNotifyQueue())
                .to(bookingExchange())
                .with(RabbitMQConstant.BOOKING_NOTIFY_ROUTING_KEY);
    }

    /** 死信交换机与死信队列，兜底存放重试后仍消费失败的消息 */
    @Bean
    public DirectExchange bookingDlxExchange() {
        return new DirectExchange(RabbitMQConstant.BOOKING_DLX_EXCHANGE, true, false);
    }

    @Bean
    public Queue bookingNotifyDlq() {
        return QueueBuilder.durable(RabbitMQConstant.BOOKING_NOTIFY_DLQ).build();
    }

    @Bean
    public Binding bookingNotifyDlqBinding() {
        return BindingBuilder.bind(bookingNotifyDlq())
                .to(bookingDlxExchange())
                .with(RabbitMQConstant.BOOKING_DLQ_ROUTING_KEY);
    }

    /** 消息体使用 JSON 序列化，反序列化以监听方法参数类型为准 */
    @Bean
    public MessageConverter rabbitMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        converter.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        return converter;
    }
}
