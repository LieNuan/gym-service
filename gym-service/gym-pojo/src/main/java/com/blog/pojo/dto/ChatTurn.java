package com.blog.pojo.dto;

import java.io.Serializable;

//放ai对话历史的单条消息
public record ChatTurn(String role, String content)implements Serializable {

}
