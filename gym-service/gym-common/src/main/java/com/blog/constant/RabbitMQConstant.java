package com.blog.constant;

/**
 * 统一定义 RabbitMQ 的交换机、队列与路由键
 */
public class RabbitMQConstant {

    /** 预约业务交换机 */
    public static final String BOOKING_EXCHANGE = "gym.booking.exchange";

    /** 预约成功通知队列 */
    public static final String BOOKING_NOTIFY_QUEUE = "gym.booking.notify.queue";

    /** 预约成功通知路由键 */
    public static final String BOOKING_NOTIFY_ROUTING_KEY = "booking.notify";

    /** 预约业务死信交换机 */
    public static final String BOOKING_DLX_EXCHANGE = "gym.booking.dlx";

    /** 预约通知死信队列，重试后仍消费失败的消息落在这里 */
    public static final String BOOKING_NOTIFY_DLQ = "gym.booking.notify.dlq";

    /** 预约通知死信路由键 */
    public static final String BOOKING_DLQ_ROUTING_KEY = "booking.notify.dlq";

    private RabbitMQConstant() {
    }
}
