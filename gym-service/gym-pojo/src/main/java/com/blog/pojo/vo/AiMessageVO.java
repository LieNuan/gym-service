package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 小程序 AI 会话历史消息
 */
@Data
public class AiMessageVO implements Serializable {

    /** 消息ID */
    private Long id;

    /** 角色：user 用户 assistant 助手 */
    private String role;

    /** 消息内容 */
    private String content;

    /** 发送时间 */
    private LocalDateTime createdAt;
}
