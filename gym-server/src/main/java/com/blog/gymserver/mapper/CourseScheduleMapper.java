package com.blog.gymserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.pojo.entity.CourseSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CourseScheduleMapper extends BaseMapper<CourseSchedule> {

    /**
     * 预约扣名额：booked_count < capacity 放在 WHERE 里由数据库保证原子性，影响行数 0 表示满员或排期已取消
     * 禁止先查再改，否则并发下会互相覆盖，导致超卖
     */
    @Update("UPDATE t_course_schedule SET booked_count = booked_count + 1 "
            + "WHERE id = #{scheduleId} AND status = 0 AND booked_count < capacity")
    int increaseBookedCount(@Param("scheduleId") Long scheduleId);

    /**
     * 取消回退名额：booked_count > 0 防止 unsigned 字段减到负数，影响行数 0 说明名额已经是 0
     */
    @Update("UPDATE t_course_schedule SET booked_count = booked_count - 1 "
            + "WHERE id = #{scheduleId} AND booked_count > 0")
    int decreaseBookedCount(@Param("scheduleId") Long scheduleId);
}
