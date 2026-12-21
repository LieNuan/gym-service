package com.blog.gymserver.service;

import com.blog.pojo.dto.AiChatDTO;
import com.blog.pojo.vo.AiChatVO;

public interface AiChatService {

    // 发送消息给 AI 助手并获取回复
    AiChatVO chat(AiChatDTO dto);
}
