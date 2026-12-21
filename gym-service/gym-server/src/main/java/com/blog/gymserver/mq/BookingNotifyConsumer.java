package com.blog.gymserver.mq;

import com.blog.constant.RabbitMQConstant;
import com.blog.gymserver.mq.message.BookingNotifyMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 预约成功通知消费者：异步处理通知逻辑，目前记录日志，后续可扩展微信订阅消息
 */
@Slf4j
@Component
public class BookingNotifyConsumer {

    @RabbitListener(queues = RabbitMQConstant.BOOKING_NOTIFY_QUEUE)
    public void handleBookingNotify(BookingNotifyMessage message) {
        log.info("收到预约成功通知：bookingId={}, memberId={}, 课程={}, 教练={}, 上课时间={}, 地点={}",
                message.getBookingId(), message.getMemberId(), message.getCourseName(),
                message.getCoachName(), message.getStartTime(), message.getRoom());
    }
}
