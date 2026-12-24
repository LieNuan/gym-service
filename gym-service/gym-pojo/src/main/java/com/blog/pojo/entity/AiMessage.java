package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 消息流水实体，对应表 t_ai_message
 * 注意：本表没有 deleted 列，不能声明 deleted 字段，否则全局逻辑删除会拼出不存在的列
 */
@Data
public class AiMessage implements Serializable {

    /** 主键ID */
    private Long id;

    /** 会话ID */
    private String sessionId;

    /** 角色：user 用户 assistant 助手 */
    private String role;

    /** 消息内容 */
    private String content;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
