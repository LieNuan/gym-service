package com.blog.gymserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.pojo.entity.Booking;
import com.blog.pojo.vo.DashboardTrendVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface BookingMapper extends BaseMapper<Booking> {

    /**
     * 按天统计区间内的新增预约数，[start, end) 左闭右开
     */
    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS `date`, COUNT(*) AS `count` FROM t_booking "
            + "WHERE created_at >= #{start} AND created_at < #{end} "
            + "GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d')")
    List<DashboardTrendVO> countDailyCreated(@Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end);

    /**
     * 爽约批量标记：课程已结束但状态仍是已预约的，统一改成爽约
     * 状态值对应枚举：b.status 0=BookingStatusEnum.BOOKED 3=NO_SHOW；s.status 0=ScheduleStatusEnum.NORMAL
     * 排期已取消的（s.status=1）不标爽约：课是场馆取消的，不算会员违约
     * 一条 JOIN UPDATE 搞定，数据量大时也只扫一次表
     */
    @Update("UPDATE t_booking b JOIN t_course_schedule s ON b.schedule_id = s.id "
            + "SET b.status = 3, b.updated_at = NOW() "
            + "WHERE b.status = 0 AND s.status = 0 AND s.end_time < NOW()")
    int markNoShowBatch();
}
