package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 小程序 AI 历史会话列表项
 */
@Data
public class AiSessionVO implements Serializable {

    /** 会话ID */
    private String sessionId;

    /** 会话标题 */
    private String title;

    /** 最后更新时间 */
    private LocalDateTime updatedAt;
}
