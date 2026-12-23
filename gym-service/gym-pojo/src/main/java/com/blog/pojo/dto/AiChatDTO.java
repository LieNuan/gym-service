package com.blog.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 小程序 AI 助手对话入参
 */
@Data
public class AiChatDTO implements Serializable {

    /** 用户发送的消息内容 */
    @NotBlank(message = "消息内容不能为空")
    private String message;

    /** 会话ID：前端生成，用于隔离多次对话 */
    @NotBlank(message = "会话ID不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_-]{1,64}$", message = "会话ID格式不正确")
    private String sessionId;
}
