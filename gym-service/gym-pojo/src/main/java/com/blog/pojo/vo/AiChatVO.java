package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 小程序 AI 助手对话返回对象
 */
@Data
public class AiChatVO implements Serializable {

    /** 模型回复内容 */
    private String reply;
}
