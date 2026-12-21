package com.blog.gymserver.service;

import com.blog.pojo.vo.DashboardStatsVO;

public interface DashboardService {

    /**
     * 后台首页统计数据
     */
    DashboardStatsVO stats();
}
