package com.blog.gymserver.task;

import com.blog.constant.RedisKeyConstant;
import com.blog.gymserver.mapper.BookingMapper;
import com.blog.gymserver.service.AppCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 爽约标记定时任务：课程结束后没人来的预约自动标为爽约
 * 每 5 分钟跑一次，标记完成记一条日志，没有可标记的就不打日志避免刷屏
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NoShowMarkTask {

    private final BookingMapper bookingMapper;

    private final AppCacheService appCacheService;

    @Scheduled(cron = "0 */5 * * * ?")
    public void markNoShow() {
        int marked = bookingMapper.markNoShowBatch();
        if (marked > 0) {
            // 已预约变爽约会影响各会员的已预约排期缓存，统一按前缀清理
            appCacheService.deleteByPrefix(RedisKeyConstant.appCacheKeyPrefix("booking:booked"));
            log.info("爽约标记任务完成，本次标记 {} 条预约", marked);
        }
    }
}
