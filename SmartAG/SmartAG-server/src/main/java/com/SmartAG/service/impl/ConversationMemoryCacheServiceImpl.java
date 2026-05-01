package com.SmartAG.service.impl;

import com.SmartAG.config.LimitConfig;
import com.SmartAG.entity.Conversation;
import com.SmartAG.mapper.ChatMemoryMapper;
import com.SmartAG.mapper.ConversationMapper;
import com.SmartAG.service.ConversationMemoryCacheService;
import com.SmartAG.vo.ChatMessageVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationMemoryCacheServiceImpl implements ConversationMemoryCacheService {

    private static final String DEFAULT_TITLE = "New Chat";
    private static final Duration CACHE_TTL = Duration.ofDays(30);
    private static final Duration EMPTY_CACHE_TTL = Duration.ofHours(1);
    private static final String META_FIELD_USER_ID = "userId";
    private static final String META_FIELD_TITLE = "title";
    private static final String META_FIELD_MESSAGE_COUNT = "messageCount";
    private static final String META_FIELD_ROUND_COUNT = "roundCount";
    private static final String META_FIELD_CREATED_AT = "createdAt";
    private static final String META_FIELD_UPDATED_AT = "updatedAt";
    private static final String META_FIELD_VISIBLE = "visible";
    private static final String META_FIELD_EMPTY = "empty";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final LimitConfig limitConfig;
    private final ConversationMapper conversationMapper;
    private final ChatMemoryMapper chatMemoryMapper;

    @Override
    public void initializeConversation(String userId, String conversationId, String title) {
        LocalDateTime now = now();
        overwriteConversationMeta(userId, conversationId, title, 0L, 0L, now, now, true);
        refreshUserConversationIndex(userId);
    }

    @Override
    public void updateConversationTitle(String userId, String conversationId, String title) {
        if (title == null || title.isBlank()) {
            return;
        }
        if (!ensureConversationCache(userId, conversationId)) {
            return;
        }
        stringRedisTemplate.opsForHash().put(metaKey(conversationId), META_FIELD_TITLE, title);
        touchConversation(userId, conversationId);
    }

    @Override
    public void appendMessages(String userId, String conversationId, List<ChatMessageVO> messages) {
        if (messages == null || messages.isEmpty()) {
            return;
        }
        if (!ensureConversationCache(userId, conversationId)) {
            return;
        }
        int appended = 0;
        int rounds = 0;
        for (ChatMessageVO message : messages) {
            if (!isValidMessage(message)) {
                continue;
            }
            String payload = toJson(message);
            if (payload == null) {
                continue;
            }
            stringRedisTemplate.opsForList().rightPush(memoryKey(conversationId), payload);
            appended++;
            if ("user".equalsIgnoreCase(message.getRole())) {
                rounds++;
            }
        }
        if (appended == 0) {
            return;
        }

        stringRedisTemplate.opsForList().trim(memoryKey(conversationId), -limitConfig.getMaxMemoryMessages(), -1);
        String metaKey = metaKey(conversationId);
        stringRedisTemplate.opsForHash().increment(metaKey, META_FIELD_MESSAGE_COUNT, appended);
        if (rounds > 0) {
            stringRedisTemplate.opsForHash().increment(metaKey, META_FIELD_ROUND_COUNT, rounds);
        }
        touchConversation(userId, conversationId);
    }

    @Override
    public List<ChatMessageVO> getRecentMessages(String userId, String conversationId) {
        if (!ensureConversationCache(userId, conversationId)) {
            return Collections.emptyList();
        }
        List<String> cached = stringRedisTemplate.opsForList().range(memoryKey(conversationId), 0, -1);
        if (cached == null || cached.isEmpty()) {
            return Collections.emptyList();
        }
        return cached.stream().map(this::fromJson).filter(Objects::nonNull).toList();
    }

    @Override
    public List<ChatMessageVO> reloadConversationCache(String userId, String conversationId) {
        return reloadConversationCacheInternal(userId, conversationId);
    }

    @Override
    public long getMessageCount(String userId, String conversationId) {
        if (!ensureConversationCache(userId, conversationId)) {
            return 0L;
        }
        return getMetaCount(conversationId, META_FIELD_MESSAGE_COUNT);
    }

    @Override
    public long getRoundCount(String userId, String conversationId) {
        if (!ensureConversationCache(userId, conversationId)) {
            return 0L;
        }
        return getMetaCount(conversationId, META_FIELD_ROUND_COUNT);
    }

    @Override
    public long getConversationCount(String userId) {
        refreshUserConversationIndex(userId);
        Long count = stringRedisTemplate.opsForZSet().zCard(userConversationsKey(userId));
        return count == null ? 0L : count;
    }

    @Override
    public void removeConversation(String userId, String conversationId) {
        stringRedisTemplate.delete(memoryKey(conversationId));
        stringRedisTemplate.delete(metaKey(conversationId));
        stringRedisTemplate.opsForZSet().remove(userConversationsKey(userId), conversationId);
        stringRedisTemplate.expire(userConversationsKey(userId), CACHE_TTL);
    }

    private boolean ensureConversationCache(String userId, String conversationId) {
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(metaKey(conversationId)))) {
            if (isEmptyPlaceholder(conversationId)) {
                refreshEmptyPlaceholderTtl(conversationId);
                return false;
            }
            refreshConversationTtl(userId, conversationId);
            return true;
        }
        return reloadConversationCacheInternal(userId, conversationId) != null;
    }

    private List<ChatMessageVO> reloadConversationCacheInternal(String userId, String conversationId) {
        Conversation conversation = resolveConversation(userId, conversationId);
        if (conversation == null) {
            cacheEmptyConversationPlaceholder(conversationId);
            stringRedisTemplate.delete(memoryKey(conversationId));
            return null;
        }
        long messageCount = chatMemoryMapper.countByConversationId(conversationId);
        long roundCount = chatMemoryMapper.countRoundsByConversationId(conversationId);
        List<ChatMessageVO> recentMessages = chatMemoryMapper.findRecentConversationMessages(
                conversationId, limitConfig.getMaxMemoryMessages());

        String memoryKey = memoryKey(conversationId);
        stringRedisTemplate.delete(memoryKey);
        if (!recentMessages.isEmpty()) {
            List<String> payloads = recentMessages.stream()
                    .filter(this::isValidMessage)
                    .map(this::toJson)
                    .filter(Objects::nonNull)
                    .toList();
            if (!payloads.isEmpty()) {
                stringRedisTemplate.opsForList().rightPushAll(memoryKey, payloads);
                stringRedisTemplate.opsForList().trim(memoryKey, -limitConfig.getMaxMemoryMessages(), -1);
            }
        }

        LocalDateTime createdAt = conversation.getCreatedAt() != null ? conversation.getCreatedAt() : now();
        LocalDateTime updatedAt = conversation.getUpdatedAt() != null ? conversation.getUpdatedAt() : now();
        String title = conversation.getTitle() != null && !conversation.getTitle().isBlank()
                ? conversation.getTitle()
                : DEFAULT_TITLE;
        boolean visible = Integer.valueOf(1).equals(conversation.getIsVisible());

        overwriteConversationMeta(userId, conversationId, title, messageCount, roundCount, createdAt, updatedAt, visible);
        refreshUserConversationIndex(userId);
        return recentMessages;
    }

    private void overwriteConversationMeta(String userId,
                                           String conversationId,
                                           String title,
                                           long messageCount,
                                           long roundCount,
                                           LocalDateTime createdAt,
                                           LocalDateTime updatedAt,
                                           boolean visible) {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put(META_FIELD_USER_ID, userId);
        meta.put(META_FIELD_TITLE, title == null || title.isBlank() ? DEFAULT_TITLE : title);
        meta.put(META_FIELD_MESSAGE_COUNT, String.valueOf(messageCount));
        meta.put(META_FIELD_ROUND_COUNT, String.valueOf(roundCount));
        meta.put(META_FIELD_CREATED_AT, createdAt.toString());
        meta.put(META_FIELD_UPDATED_AT, updatedAt.toString());
        meta.put(META_FIELD_VISIBLE, Boolean.toString(visible));
        meta.put(META_FIELD_EMPTY, Boolean.FALSE.toString());
        stringRedisTemplate.opsForHash().putAll(metaKey(conversationId), meta);
        refreshConversationTtl(userId, conversationId);
    }

    private void cacheEmptyConversationPlaceholder(String conversationId) {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put(META_FIELD_EMPTY, Boolean.TRUE.toString());
        stringRedisTemplate.opsForHash().putAll(metaKey(conversationId), meta);
        refreshEmptyPlaceholderTtl(conversationId);
    }

    private void refreshUserConversationIndex(String userId) {
        String key = userConversationsKey(userId);
        stringRedisTemplate.delete(key);
        List<Conversation> conversations = conversationMapper.findByUserId(userId);
        for (Conversation conversation : conversations) {
            double score = conversation.getUpdatedAt() == null
                    ? 0D
                    : conversation.getUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
            stringRedisTemplate.opsForZSet().add(key, conversation.getConversationId(), score);
        }
        stringRedisTemplate.expire(key, CACHE_TTL);
    }

    private void touchConversation(String userId, String conversationId) {
        LocalDateTime now = now();
        stringRedisTemplate.opsForHash().put(metaKey(conversationId), META_FIELD_UPDATED_AT, now.toString());
        stringRedisTemplate.opsForHash().put(metaKey(conversationId), META_FIELD_VISIBLE, Boolean.TRUE.toString());
        refreshUserConversationIndex(userId);
        refreshConversationTtl(userId, conversationId);
    }

    private long getMetaCount(String conversationId, String field) {
        Object raw = stringRedisTemplate.opsForHash().get(metaKey(conversationId), field);
        return raw == null ? 0L : Long.parseLong(raw.toString());
    }

    private boolean isEmptyPlaceholder(String conversationId) {
        Object raw = stringRedisTemplate.opsForHash().get(metaKey(conversationId), META_FIELD_EMPTY);
        return raw != null && Boolean.parseBoolean(raw.toString());
    }

    private Conversation resolveConversation(String userId, String conversationId) {
        return conversationMapper.findByUserId(userId).stream()
                .filter(conversation -> conversationId.equals(conversation.getConversationId()))
                .findFirst()
                .orElse(null);
    }

    private void refreshConversationTtl(String userId, String conversationId) {
        stringRedisTemplate.expire(memoryKey(conversationId), CACHE_TTL);
        stringRedisTemplate.expire(metaKey(conversationId), CACHE_TTL);
        stringRedisTemplate.expire(userConversationsKey(userId), CACHE_TTL);
    }

    private void refreshEmptyPlaceholderTtl(String conversationId) {
        stringRedisTemplate.expire(metaKey(conversationId), EMPTY_CACHE_TTL);
    }

    private boolean isValidMessage(ChatMessageVO message) {
        return message != null && message.getContent() != null && !message.getContent().isBlank();
    }

    private String toJson(ChatMessageVO message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize cached chat message, role={}", message.getRole(), ex);
            return null;
        }
    }

    private ChatMessageVO fromJson(String payload) {
        try {
            return objectMapper.readValue(payload, ChatMessageVO.class);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to deserialize cached chat message", ex);
            return null;
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now();
    }

    private String memoryKey(String conversationId) {
        return "chat:memory:" + conversationId;
    }

    private String metaKey(String conversationId) {
        return "chat:meta:" + conversationId;
    }

    private String userConversationsKey(String userId) {
        return "user:conversations:" + userId;
    }
}
