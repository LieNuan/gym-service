package com.blog.pojo.dto;

import jakarta.validation.constraints.NotBlank;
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
}
