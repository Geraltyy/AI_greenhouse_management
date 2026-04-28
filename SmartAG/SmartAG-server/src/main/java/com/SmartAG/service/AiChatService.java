package com.SmartAG.service;

import com.SmartAG.dto.ChatRequest;
import com.SmartAG.vo.ChatHistoryVO;
import com.SmartAG.vo.ChatMessageVO;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;

import java.util.List;


public interface AiChatService {

    // 1. 加载往期对话列表
    List<ChatHistoryVO> listConversations();

    boolean hideConversation(String conversationId);

    List<ChatMessageVO> listConversationMessages(String conversationId);

    // 2. 流式聊天（支持新/继续 + 多轮 Tool + 逐字输出）
    Flux<ServerSentEvent<String>> chatStream(ChatRequest chatRequest);
}
