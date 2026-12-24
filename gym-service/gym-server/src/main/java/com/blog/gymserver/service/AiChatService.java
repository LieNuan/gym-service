package com.blog.gymserver.service;

import com.blog.pojo.dto.AiChatDTO;
import com.blog.pojo.vo.AiChatVO;
import com.blog.pojo.vo.AiMessageVO;
import com.blog.pojo.vo.AiSessionVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

public interface AiChatService {

    // 发送消息给 AI 助手并获取回复
    AiChatVO chat(AiChatDTO dto);

    // 发送消息给 AI 助手，通过 SSE 流式推送回复内容
    SseEmitter chatStream(AiChatDTO dto, Long memberId);

    // 清空当前会员某次会话的对话记忆
    void clearMemory(String sessionId);

    // 查询当前会员的历史会话列表
    List<AiSessionVO> listSessions();

    // 查询当前会员某次会话的完整历史消息
    List<AiMessageVO> listMessages(String sessionId);
}
