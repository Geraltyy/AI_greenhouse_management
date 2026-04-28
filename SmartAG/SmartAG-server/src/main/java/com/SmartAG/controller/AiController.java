package com.SmartAG.controller;

import com.SmartAG.dto.ChatRequest;
import com.SmartAG.service.AiChatService;
import com.SmartAG.vo.ChatHistoryVO;
import com.SmartAG.vo.ChatMessageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * ai相关部分为个人额外开发，不纳入毕业论文部分
 */
@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiChatService aiChatService;

    // 加载历史对话列表
    @GetMapping("/conversations")
    public List<ChatHistoryVO> getHistory() {
        return aiChatService.listConversations();
    }
    //加载历史对话消息
    @GetMapping("/conversations/{conversationId}/messages")
    public List<ChatMessageVO> getConversationMessages(@PathVariable String conversationId) {
        return aiChatService.listConversationMessages(conversationId);
    }
    //删除历史对话
    @DeleteMapping("/deleteConversations/{conversationId}")
    public boolean hideConversation(@PathVariable String conversationId) {
        return aiChatService.hideConversation(conversationId);
    }

    // 流式聊天接口（SSE）
    @PostMapping(value = {"/chat", "/v1/chat/completions"}, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(@Valid @RequestBody ChatRequest chatRequest) {
        return aiChatService.chatStream(chatRequest);
    }
}
