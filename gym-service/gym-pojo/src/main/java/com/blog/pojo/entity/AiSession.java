package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 会话实体，对应表 t_ai_session
 * 注意：本表没有 deleted 列，不能声明 deleted 字段，否则全局逻辑删除会拼出不存在的列
 */
@Data
public class AiSession implements Serializable {

    /** 主键ID */
    private Long id;

    /** 会员ID */
    private Long memberId;

    /** 会话ID */
    private String sessionId;

    /** 会话标题，取首条用户消息 */
    private String title;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
