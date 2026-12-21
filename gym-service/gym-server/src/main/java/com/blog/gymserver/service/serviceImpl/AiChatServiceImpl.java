package com.blog.gymserver.service.serviceImpl;

import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.gymserver.service.AiChatService;
import com.blog.pojo.dto.AiChatDTO;
import com.blog.pojo.vo.AiChatVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Slf4j
@Service
public class AiChatServiceImpl implements AiChatService {

    private final ChatClient chatClient;

    @Override
    public AiChatVO chat(AiChatDTO dto) {
        Long memberId = UserContext.getMemberId();
        String reply;
        try {
            reply = chatClient.prompt()
                    .user(dto.getMessage())
                    .call()
                    .content();
        } catch (Exception e) {
            // 外部模型调用属于不可控边界，统一转换成业务提示，避免把底层异常透给前端
            log.error("AI 对话调用失败，memberId={}", memberId, e);
            throw new BusinessException("AI 助手暂时无法回复，请稍后重试");
        }
        AiChatVO vo = new AiChatVO();
        vo.setReply(reply);
        return vo;
    }
}
