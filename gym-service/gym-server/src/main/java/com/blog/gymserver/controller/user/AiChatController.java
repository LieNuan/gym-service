package com.blog.gymserver.controller.user;

import com.blog.context.UserContext;
import com.blog.gymserver.service.AiChatService;
import com.blog.pojo.dto.AiChatDTO;
import com.blog.pojo.vo.AiChatVO;
import com.blog.pojo.vo.AiMessageVO;
import com.blog.pojo.vo.AiSessionVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 小程序 AI 助手对话
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "小程序AI助手", description = "小程序端与健身房智能助手对话")
@RequestMapping("/api/app/ai")
public class AiChatController {

    private final AiChatService aiChatService;

    @Operation(summary = "发送消息给 AI 助手")
    @PostMapping("/chat")
    public Result<AiChatVO> chat(@Valid @RequestBody AiChatDTO dto) {
        log.info("小程序AI对话：memberId={}, sessionId={}, message={}",
                UserContext.getMemberId(), dto.getSessionId(), dto.getMessage());
        return Result.success(aiChatService.chat(dto));
    }

    @Operation(summary = "发送消息给 AI 助手（SSE 流式返回）")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody AiChatDTO dto) {
        // 必须在请求线程取出 memberId，异步回调线程里 ThreadLocal 取不到
        Long memberId = UserContext.getMemberId();
        log.info("小程序AI流式对话：memberId={}, sessionId={}, message={}",
                memberId, dto.getSessionId(), dto.getMessage());
        return aiChatService.chatStream(dto, memberId);
    }

    @Operation(summary = "清空当前会话记忆")
    @DeleteMapping("/memory")
    public Result<Void> clearMemory(@RequestParam String sessionId) {
        log.info("小程序清空AI对话记忆：memberId={}, sessionId={}", UserContext.getMemberId(), sessionId);
        aiChatService.clearMemory(sessionId);
        return Result.success();
    }

    @Operation(summary = "查询历史会话列表")
    @GetMapping("/sessions")
    public Result<List<AiSessionVO>> listSessions() {
        log.info("小程序查询AI历史会话：memberId={}", UserContext.getMemberId());
        return Result.success(aiChatService.listSessions());
    }

    @Operation(summary = "查询指定会话的历史消息")
    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<AiMessageVO>> listMessages(@PathVariable String sessionId) {
        log.info("小程序查询AI会话消息：memberId={}, sessionId={}", UserContext.getMemberId(), sessionId);
        return Result.success(aiChatService.listMessages(sessionId));
    }
}
