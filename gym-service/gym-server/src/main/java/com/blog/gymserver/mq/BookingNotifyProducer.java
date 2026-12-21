package com.blog.gymserver.mq;

import com.blog.constant.RabbitMQConstant;
import com.blog.gymserver.mq.message.BookingNotifyMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 预约成功通知生产者
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingNotifyProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 事务提交后再发送预约成功消息，避免事务回滚时发出无效通知
     */
    public void sendAfterCommit(BookingNotifyMessage message) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(message);
                }
            });
            return;
        }
        send(message);
    }

    private void send(BookingNotifyMessage message) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConstant.BOOKING_EXCHANGE,
                    RabbitMQConstant.BOOKING_NOTIFY_ROUTING_KEY, message);
            log.info("预约成功通知消息已发送，bookingId={}, memberId={}", message.getBookingId(), message.getMemberId());
        } catch (Exception e) {
            // 通知属于非核心链路，发送失败只记录日志，不能影响预约结果
            log.error("预约成功通知消息发送失败，bookingId={}, memberId={}", message.getBookingId(), message.getMemberId(), e);
        }
    }
}
