package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.constant.RedisKeyConstant;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.AiMessageMapper;
import com.blog.gymserver.mapper.AiSessionMapper;
import com.blog.gymserver.service.AiChatService;
import com.blog.pojo.dto.AiChatDTO;
import com.blog.pojo.dto.ChatTurn;
import com.blog.pojo.entity.AiMessage;
import com.blog.pojo.entity.AiSession;
import com.blog.pojo.vo.AiChatVO;
import com.blog.pojo.vo.AiMessageVO;
import com.blog.pojo.vo.AiSessionVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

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
    // SSE 流式对话的超时时间（毫秒）
    private static final long STREAM_TIMEOUT = 60_000L;

    private final ChatClient chatClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final AiSessionMapper aiSessionMapper;
    private final AiMessageMapper aiMessageMapper;

    @Override
    public AiChatVO chat(AiChatDTO dto) {
        Long memberId = UserContext.getMemberId();
        String sessionId = dto.getSessionId();
        List<ChatTurn> history = loadHistory(memberId, sessionId);
        String reply;
        //历史记录和现在的一起交给ai
        List<Message> messages = buildMessages(history, dto.getMessage());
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
        // AI 回复成功后立即把本轮对话追加写库，并同步刷新短期上下文缓存
        persistTurn(memberId, sessionId, dto.getMessage(), reply, history);
        AiChatVO vo = new AiChatVO();
        vo.setReply(reply);
        return vo;
    }

    @Override
    public SseEmitter chatStream(AiChatDTO dto, Long memberId) {
        String sessionId = dto.getSessionId();
        // 在请求线程里先同步读取历史，后续 Reactor 回调线程不再依赖请求上下文
        List<ChatTurn> history = loadHistory(memberId, sessionId);
        List<Message> messages = buildMessages(history, dto.getMessage());

        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT);
        StringBuilder fullReply = new StringBuilder();
        // 保证流式回调与超时/断开回调只走一次收尾逻辑
        AtomicBoolean finished = new AtomicBoolean(false);
        AtomicReference<Disposable> subscriptionRef = new AtomicReference<>();

        Disposable subscription = chatClient.prompt()
                .messages(messages)
                .stream()
                .content()
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(chunk -> {
                    if (finished.get()) {
                        return;
                    }
                    try {
                        fullReply.append(chunk);
                        // 指定 TEXT_PLAIN，避免 Jackson 把字符串再包一层引号
                        emitter.send(SseEmitter.event()
                                .name("message")
                                .data(chunk, MediaType.TEXT_PLAIN));
                    } catch (Exception e) {
                        // 客户端断开或发送失败，终止本次流
                        finished.set(true);
                        log.warn("AI 流式回复发送失败，memberId={}, sessionId={}", memberId, sessionId, e);
                        disposeQuietly(subscriptionRef);
                    }
                }, error -> {
                    if (!finished.compareAndSet(false, true)) {
                        return;
                    }
                    log.error("AI 流式对话调用失败，memberId={}", memberId, error);
                    try {
                        // 响应已提交，全局异常处理器接管不了，只能在流内发错误事件
                        emitter.send(SseEmitter.event()
                                .name("error")
                                .data("AI 助手暂时无法回复，请稍后重试", MediaType.TEXT_PLAIN));
                    } catch (Exception ignored) {
                    }
                    emitter.complete();
                }, () -> {
                    if (!finished.compareAndSet(false, true)) {
                        return;
                    }
                    // 流正常结束再落库
                    try {
                        persistTurn(memberId, sessionId, dto.getMessage(), fullReply.toString(), history);
                    } catch (Exception e) {
                        log.error("AI 流式对话落库失败，memberId={}, sessionId={}", memberId, sessionId, e);
                    }
                    try {
                        emitter.send(SseEmitter.event().name("done").data(""));
                    } catch (Exception ignored) {
                    }
                    emitter.complete();
                });
        subscriptionRef.set(subscription);
        // 极端情况下回调已在赋值前同步结束，这里补一次释放
        if (finished.get()) {
            disposeQuietly(subscriptionRef);
        }

        emitter.onTimeout(() -> {
            if (!finished.compareAndSet(false, true)) {
                return;
            }
            log.warn("AI 流式对话超时，memberId={}, sessionId={}", memberId, sessionId);
            disposeQuietly(subscriptionRef);
            try {
                emitter.send(SseEmitter.event()
                        .name("error")
                        .data("AI 助手回复超时，请稍后重试", MediaType.TEXT_PLAIN));
            } catch (Exception ignored) {
            }
            emitter.complete();
        });
        emitter.onError(e -> {
            finished.set(true);
            log.warn("AI 流式对话连接异常，memberId={}, sessionId={}", memberId, sessionId, e);
            disposeQuietly(subscriptionRef);
        });
        emitter.onCompletion(() -> {
            finished.set(true);
            disposeQuietly(subscriptionRef);
        });

        return emitter;
    }

    // 拼装交给模型的消息列表：历史对话 + 本轮用户提问
    private List<Message> buildMessages(List<ChatTurn> history, String message) {
        List<Message> messages = new ArrayList<>();
        for (ChatTurn turn : history) {
            if ("user".equals(turn.role())) {
                messages.add(new UserMessage(turn.content()));
            } else {
                messages.add(new AssistantMessage(turn.content()));
            }
        }
        messages.add(new UserMessage(message));
        return messages;
    }

    private void disposeQuietly(AtomicReference<Disposable> subscriptionRef) {
        Disposable disposable = subscriptionRef.get();
        if (disposable != null && !disposable.isDisposed()) {
            disposable.dispose();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearMemory(String sessionId) {
        if (sessionId == null || !sessionId.matches(SESSION_ID_REGEX)) {
            throw new BusinessException("会话ID格式不正确");
        }
        Long memberId = UserContext.getMemberId();
        // 先按 member_id + session_id 校验归属，确认是本人的会话后再删消息，防止越权删除
        AiSession session = aiSessionMapper.selectOne(new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getMemberId, memberId)
                .eq(AiSession::getSessionId, sessionId));
        if (session != null) {
            aiMessageMapper.delete(new LambdaQueryWrapper<AiMessage>()
                    .eq(AiMessage::getSessionId, sessionId));
            aiSessionMapper.deleteById(session.getId());
        }
        stringRedisTemplate.delete(RedisKeyConstant.aiMemoryKey(memberId, sessionId));
        log.info("清空AI对话记忆：memberId={}, sessionId={}", memberId, sessionId);
    }

    @Override
    public List<AiSessionVO> listSessions() {
        Long memberId = UserContext.getMemberId();
        List<AiSession> sessions = aiSessionMapper.selectList(new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getMemberId, memberId)
                .orderByDesc(AiSession::getUpdatedAt)
                .orderByDesc(AiSession::getId)
                .last("LIMIT 50"));
        List<AiSessionVO> list = new ArrayList<>();
        for (AiSession session : sessions) {
            AiSessionVO vo = new AiSessionVO();
            vo.setSessionId(session.getSessionId());
            vo.setTitle(StringUtils.hasText(session.getTitle()) ? session.getTitle() : "新会话");
            vo.setUpdatedAt(session.getUpdatedAt());
            list.add(vo);
        }
        return list;
    }

    @Override
    public List<AiMessageVO> listMessages(String sessionId) {
        if (sessionId == null || !sessionId.matches(SESSION_ID_REGEX)) {
            throw new BusinessException("会话ID格式不正确");
        }
        Long memberId = UserContext.getMemberId();
        // 先按 member_id + session_id 校验会话归属，非本人会话直接返回空，防止越权读取
        AiSession session = aiSessionMapper.selectOne(new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getMemberId, memberId)
                .eq(AiSession::getSessionId, sessionId));
        if (session == null) {
            return new ArrayList<>();
        }
        List<AiMessage> records = aiMessageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, sessionId)
                .orderByAsc(AiMessage::getId));
        List<AiMessageVO> list = new ArrayList<>();
        for (AiMessage record : records) {
            AiMessageVO vo = new AiMessageVO();
            vo.setId(record.getId());
            vo.setRole(record.getRole());
            vo.setContent(record.getContent());
            vo.setCreatedAt(record.getCreatedAt());
            list.add(vo);
        }
        return list;
    }

    // 本轮对话落库：会话元数据 + 两条消息流水
    private void persistTurn(Long memberId, String sessionId, String userMessage, String reply,
                             List<ChatTurn> history) {
        AiSession session = aiSessionMapper.selectOne(new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getMemberId, memberId)
                .eq(AiSession::getSessionId, sessionId));
        LocalDateTime now = LocalDateTime.now();
        if (session == null) {
            session = new AiSession();
            session.setMemberId(memberId);
            session.setSessionId(sessionId);
            session.setTitle(buildTitle(userMessage));
            session.setCreatedAt(now);
            session.setUpdatedAt(now);
            aiSessionMapper.insert(session);
        } else {
            // 已有会话只刷新更新时间，标题保留首次提问内容
            session.setUpdatedAt(now);
            aiSessionMapper.updateById(session);
        }
        AiMessage userMsg = new AiMessage();
        userMsg.setSessionId(sessionId);
        userMsg.setRole("user");
        userMsg.setContent(userMessage);
        userMsg.setCreatedAt(now);
        aiMessageMapper.insert(userMsg);

        AiMessage assistantMsg = new AiMessage();
        assistantMsg.setSessionId(sessionId);
        assistantMsg.setRole("assistant");
        assistantMsg.setContent(reply);
        assistantMsg.setCreatedAt(now);
        aiMessageMapper.insert(assistantMsg);

        history.add(new ChatTurn("user", userMessage));
        history.add(new ChatTurn("assistant", reply));
        saveHistory(memberId, sessionId, history);
    }

    // 会话标题取首条用户消息前 20 个字符
    private String buildTitle(String message) {
        String text = message == null ? "" : message.trim();
        if (text.isEmpty()) {
            return "新会话";
        }
        return text.length() > 20 ? text.substring(0, 20) : text;
    }

    //读写历史：Redis 只缓存给模型的最近 N 条，缓存未命中时从数据库恢复
    private List<ChatTurn> loadHistory(Long memberId, String sessionId){
        String json = stringRedisTemplate.opsForValue().get(RedisKeyConstant.aiMemoryKey(memberId, sessionId));
        if(StringUtils.hasText(json)){
            try {
                //Java有类型擦除,让java知道是list<chartturn>,而不是object
                return objectMapper.readValue(json, new TypeReference<List<ChatTurn>>(){});
            } catch (Exception e) {
                log.warn("读取ai对话记忆失败,丢弃重建,memberId={}", memberId, e);
            }
        }
        // 先用 member_id + session_id 确认会话归属，再查该会话的最近消息
        AiSession session = aiSessionMapper.selectOne(new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getMemberId, memberId)
                .eq(AiSession::getSessionId, sessionId));
        if (session == null) {
            return new ArrayList<>();
        }
        List<AiMessage> records = aiMessageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, sessionId)
                .orderByDesc(AiMessage::getId)
                .last("LIMIT " + MAX_HISTORY_SIZE));
        // 倒序查出最近 N 条，再反转成时间正序交给模型
        List<ChatTurn> history = new ArrayList<>();
        for (int i = records.size() - 1; i >= 0; i--) {
            AiMessage record = records.get(i);
            history.add(new ChatTurn(record.getRole(), record.getContent()));
        }
        saveHistory(memberId, sessionId, history);
        return history;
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
