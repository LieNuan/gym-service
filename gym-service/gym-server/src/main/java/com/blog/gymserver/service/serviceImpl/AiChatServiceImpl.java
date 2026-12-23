package com.blog.gymserver.service.serviceImpl;

import com.blog.constant.RedisKeyConstant;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.gymserver.service.AiChatService;
import com.blog.pojo.dto.AiChatDTO;
import com.blog.pojo.dto.ChatTurn;
import com.blog.pojo.vo.AiChatVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Slf4j
@Service
public class AiChatServiceImpl implements AiChatService {
    //设置大小,省token
    private static final int MAX_HISTORY_SIZE = 20;
    //30分钟自动过期
    private static final Duration MAX_HISTORY_TIME = Duration.ofMinutes(30);
    // 会话ID只允许字母、数字、下划线、短横线，避免拼进 Redis key 时出现非法字符
    private static final String SESSION_ID_REGEX = "^[a-zA-Z0-9_-]{1,64}$";

    private final ChatClient chatClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public AiChatVO chat(AiChatDTO dto) {
        Long memberId = UserContext.getMemberId();
        String sessionId = dto.getSessionId();
        List<ChatTurn> history = loadHistory(memberId, sessionId);
        String reply;
        //历史记录和现在的一起交给ai
        List<Message> messages = new ArrayList<>();
        for(ChatTurn turn : history){
            if("user".equals(turn.role())){
                messages.add(new UserMessage(turn.content()));
            }else{
                messages.add(new AssistantMessage(turn.content()));
            }
        }
        messages.add(new UserMessage(dto.getMessage()));
        try {
            reply = chatClient.prompt()
                    .messages(messages)
                    .call()
                    .content();
        } catch (Exception e) {
            // 外部模型调用属于不可控边界，统一转换成业务提示，避免把底层异常透给前端
            log.error("AI 对话调用失败，memberId={}", memberId, e);
            throw new BusinessException("AI 助手暂时无法回复，请稍后重试");
        }
        AiChatVO vo = new AiChatVO();
        history.add(new ChatTurn("user", dto.getMessage()));
        history.add(new ChatTurn("assistant", reply));
        saveHistory(memberId, sessionId, history);
        vo.setReply(reply);
        return vo;
    }

    @Override
    public void clearMemory(String sessionId) {
        if (sessionId == null || !sessionId.matches(SESSION_ID_REGEX)) {
            throw new BusinessException("会话ID格式不正确");
        }
        Long memberId = UserContext.getMemberId();
        stringRedisTemplate.delete(RedisKeyConstant.aiMemoryKey(memberId, sessionId));
        log.info("清空AI对话记忆：memberId={}, sessionId={}", memberId, sessionId);
    }

    //读写历史
    private List<ChatTurn> loadHistory(Long memberId, String sessionId){
        String json = stringRedisTemplate.opsForValue().get(RedisKeyConstant.aiMemoryKey(memberId, sessionId));
        if(!StringUtils.hasText(json)){
            return new ArrayList<>();
        }
        try {
            //Java有类型擦除,让java知道是list<chartturn>,而不是object
            return objectMapper.readValue(json, new TypeReference<List<ChatTurn>>(){});
        } catch (Exception e) {
            log.warn("读取ai对话记忆失败,丢弃重建,memberId={}", memberId, e);
            return new ArrayList<>();
        }
    }

    private void saveHistory(Long memberId, String sessionId, List<ChatTurn> history){
        try {
            if(history.size()>MAX_HISTORY_SIZE){
                history = new ArrayList<>(history.subList(history.size()-MAX_HISTORY_SIZE, history.size()));
            }
            //设置redis
            stringRedisTemplate.opsForValue().set(
                    RedisKeyConstant.aiMemoryKey(memberId, sessionId),
                    objectMapper.writeValueAsString(history),
                    MAX_HISTORY_TIME
            );
        } catch (Exception e) {
            log.warn("写入Ai对话记忆失败,memberId={}", memberId, e);
        }
    }
}
