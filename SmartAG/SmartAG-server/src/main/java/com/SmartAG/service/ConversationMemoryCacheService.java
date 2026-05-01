package com.SmartAG.service;

import com.SmartAG.vo.ChatMessageVO;

import java.util.List;

public interface ConversationMemoryCacheService {

    void initializeConversation(String userId, String conversationId, String title);

    void updateConversationTitle(String userId, String conversationId, String title);

    void appendMessages(String userId, String conversationId, List<ChatMessageVO> messages);

    List<ChatMessageVO> getRecentMessages(String userId, String conversationId);

    List<ChatMessageVO> reloadConversationCache(String userId, String conversationId);

    long getMessageCount(String userId, String conversationId);

    long getRoundCount(String userId, String conversationId);

    long getConversationCount(String userId);

    void removeConversation(String userId, String conversationId);
}
