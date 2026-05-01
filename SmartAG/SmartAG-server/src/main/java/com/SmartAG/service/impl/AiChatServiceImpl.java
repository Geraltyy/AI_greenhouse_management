package com.SmartAG.service.impl;

import com.SmartAG.config.LimitConfig;
import com.SmartAG.constant.AiModelConstant;
import com.SmartAG.constant.AiPromptConstant;
import com.SmartAG.context.UserContext;
import com.SmartAG.dto.ChatRequest;
import com.SmartAG.entity.Conversation;
import com.SmartAG.mapper.ConversationMapper;
import com.SmartAG.service.AiChatService;
import com.SmartAG.service.ConversationMemoryCacheService;
import com.SmartAG.utils.ToolProgressContext;
import com.SmartAG.vo.AiReasoningResultVO;
import com.SmartAG.vo.ChatHistoryVO;
import com.SmartAG.vo.ChatMessageVO;
import com.SmartAG.vo.OpenAiChatCompletionChunkVO;
import com.SmartAG.vo.OpenAiErrorResponseVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

@Slf4j
@Service
public class AiChatServiceImpl implements AiChatService {

    private static final String DEFAULT_TITLE = "New Chat";
    private static final String CHUNK_OBJECT = "chat.completion.chunk";
    private static final String ERROR_TYPE = "invalid_request_error";

    @Qualifier("chatClient")
    private final ChatClient toolChatClient;
    @Qualifier("streamChatClient")
    private final ChatClient streamChatClient;
    @Qualifier("titleClient")
    private final ChatClient titleClient;
    @Qualifier("aiReasoningExecutor")
    private final Executor aiReasoningExecutor;
    @Qualifier("aiTitleExecutor")
    private final Executor aiTitleExecutor;
    @Qualifier("aiWatchdogScheduler")
    private final ScheduledExecutorService aiWatchdogScheduler;

    private final LimitConfig limitConfig;
    private final ConversationMapper conversationMapper;
    private final ConversationMemoryCacheService conversationMemoryCacheService;
    private final ObjectMapper objectMapper;

    public AiChatServiceImpl(@Qualifier("chatClient") ChatClient toolChatClient,
                             @Qualifier("streamChatClient") ChatClient streamChatClient,
                             @Qualifier("titleClient") ChatClient titleClient,
                             @Qualifier("aiReasoningExecutor") Executor aiReasoningExecutor,
                             @Qualifier("aiTitleExecutor") Executor aiTitleExecutor,
                             @Qualifier("aiWatchdogScheduler") ScheduledExecutorService aiWatchdogScheduler,
                             LimitConfig limitConfig,
                             ConversationMapper conversationMapper,
                             ConversationMemoryCacheService conversationMemoryCacheService,
                             ObjectMapper objectMapper) {
        this.toolChatClient = toolChatClient;
        this.streamChatClient = streamChatClient;
        this.titleClient = titleClient;
        this.aiReasoningExecutor = aiReasoningExecutor;
        this.aiTitleExecutor = aiTitleExecutor;
        this.aiWatchdogScheduler = aiWatchdogScheduler;
        this.limitConfig = limitConfig;
        this.conversationMapper = conversationMapper;
        this.conversationMemoryCacheService = conversationMemoryCacheService;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<ChatHistoryVO> listConversations() {
        return conversationMapper.findByUserId(UserContext.getUserId()).stream()
                .map(c -> new ChatHistoryVO(c.getConversationId(), c.getTitle(), c.getCreatedAt()))
                .toList();
    }

    @Override
    public boolean hideConversation(String conversationId) {
        if (conversationId == null || conversationId.isBlank()) {
            return false;
        }
        String userId = UserContext.getUserId();
        boolean hidden = conversationMapper.hideConversation(conversationId, userId) > 0;
        if (hidden) {
            conversationMemoryCacheService.removeConversation(userId, conversationId);
        }
        return hidden;
    }

    @Override
    public List<ChatMessageVO> listConversationMessages(String conversationId) {
        if (conversationId == null || conversationId.isBlank()) {
            return List.of();
        }
        if (!isConversationOwnedByCurrentUser(conversationId)) {
            return List.of();
        }
        return conversationMemoryCacheService.reloadConversationCache(UserContext.getUserId(), conversationId);
    }

    @Override
    public Flux<ServerSentEvent<String>> chatStream(ChatRequest chatRequest) {
        long streamStartNs = System.nanoTime();
        String userId = UserContext.getUserId();
        String userMessage = chatRequest.resolveUserMessage();

        ConversationSession session = prepareConversationSession(chatRequest, userId);
        if (session.errorFlux() != null) {
            return session.errorFlux();
        }

        String conversationId = session.conversationId();
        boolean isNew = session.isNew();
        final String completionId = "chatcmpl-" + UUID.randomUUID().toString().replace("-", "");
        final String responseModel = AiModelConstant.CHAT_MODEL;

        log.info("AI chat stream started, conversationId={}, isNew={}", conversationId, isNew);

        Sinks.Many<ServerSentEvent<String>> progressSink = Sinks.many().unicast().onBackpressureBuffer();
        AtomicLong lastProgressAtMs = new AtomicLong(System.currentTimeMillis());
        AtomicBoolean toolInvoked = new AtomicBoolean(false);
        StringBuilder assistantReplyBuilder = new StringBuilder();

        Consumer<String> progressConsumer = message -> {
            String normalized = normalizeProgressMessage(message);
            if (normalized == null) {
                return;
            }
            if (message != null && message.startsWith("[TOOL]")) {
                toolInvoked.set(true);
            }
            lastProgressAtMs.set(System.currentTimeMillis());
            progressSink.tryEmitNext(buildReasoningChunkEvent(
                    completionId,
                    responseModel,
                    conversationId,
                    null,
                    normalized
            ));
        };

        CompletableFuture<String> titleFuture = null;
        if (isNew) {
            titleFuture = CompletableFuture.supplyAsync(() -> {
                long titleStartNs = System.nanoTime();
                try {
                    String title = generateTitle(userMessage);
                    String safeTitle = trimToNull(title);
                    if (safeTitle != null) {
                        conversationMapper.updateTitle(conversationId, safeTitle);
                        conversationMemoryCacheService.updateConversationTitle(userId, conversationId, safeTitle);
                    }
                    long elapsedMs = Duration.ofNanos(System.nanoTime() - titleStartNs).toMillis();
                    log.info("AI title generation completed, conversationId={}, elapsedMs={}", conversationId, elapsedMs);
                    return safeTitle;
                } catch (Exception ex) {
                    long elapsedMs = Duration.ofNanos(System.nanoTime() - titleStartNs).toMillis();
                    log.warn("AI title generation failed, conversationId={}, elapsedMs={}, reason={}",
                            conversationId, elapsedMs, ex.getMessage(), ex);
                    throw ex;
                }
            }, aiTitleExecutor);
        }

        CompletableFuture<AiReasoningResultVO> reasoningTask = CompletableFuture.supplyAsync(() -> {
            long reasoningStartNs = System.nanoTime();
            ToolProgressContext.setConsumer(progressConsumer);
            try {
                progressConsumer.accept("[TOOL] Analyzing the question and invoking greenhouse tools...");
                String reasoningResult = toolChatClient.prompt()
                        .system(buildToolPrompt())
                        .user(userMessage)
                        .call()
                        .content();
                long elapsedMs = Duration.ofNanos(System.nanoTime() - reasoningStartNs).toMillis();
                log.info("AI reasoning completed, conversationId={}, elapsedMs={}", conversationId, elapsedMs);
                return parseReasoningResult(reasoningResult);
            } catch (Exception ex) {
                long elapsedMs = Duration.ofNanos(System.nanoTime() - reasoningStartNs).toMillis();
                log.warn("AI reasoning failed, conversationId={}, elapsedMs={}, reason={}",
                        conversationId, elapsedMs, ex.getMessage(), ex);
                throw ex;
            } finally {
                progressSink.tryEmitNext(buildReasoningChunkEvent(
                        completionId,
                        responseModel,
                        conversationId,
                        null,
                        "Tool execution completed. Generating final answer..."
                ));
                progressSink.tryEmitComplete();
                ToolProgressContext.clear();
            }
        }, aiReasoningExecutor);
        CompletableFuture<AiReasoningResultVO> reasoningFuture =
                applyToolIdleTimeout(reasoningTask, lastProgressAtMs, toolInvoked, conversationId);

        Flux<ServerSentEvent<String>> initialStream = Flux.just(
                buildRoleChunkEvent(
                        completionId,
                        responseModel,
                        conversationId,
                        isNew ? DEFAULT_TITLE : null,
                        "assistant"
                ),
                buildReasoningChunkEvent(
                        completionId,
                        responseModel,
                        conversationId,
                        null,
                        "Starting analysis..."
                )
        );

        Flux<ServerSentEvent<String>> titleStream = titleFuture == null
                ? Flux.empty()
                : Mono.fromFuture(titleFuture)
                .timeout(Duration.ofSeconds(12))
                .filter(title -> title != null && !title.isBlank())
                .map(title -> buildMetaChunkEvent(completionId, responseModel, conversationId, title))
                .onErrorResume(ex -> Mono.empty())
                .flux();

        Flux<ServerSentEvent<String>> finalAnswerStream = Mono.fromFuture(reasoningFuture)
                .timeout(Duration.ofSeconds(60))
                .flatMapMany(reasoningResult -> {
                    if (reasoningResult == null || !hasReasoningContent(reasoningResult)) {
                        return Flux.just(buildErrorEvent(
                                conversationId,
                                "Tool reasoning returned an empty result.",
                                ERROR_TYPE,
                                "reasoning_empty"
                        ));
                    }

                    Flux<ServerSentEvent<String>> streamContent = streamChatClient.prompt()
                            .system(buildAnswerPrompt(serializeReasoningResult(reasoningResult)))
                            .user(userMessage)
                            .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                            .stream()
                            .content()
                            .filter(chunk -> chunk != null && !chunk.isBlank())
                            .doOnNext(assistantReplyBuilder::append)
                            .map(chunk -> buildContentChunkEvent(completionId, responseModel, conversationId, chunk))
                            .switchIfEmpty(Flux.just(buildErrorEvent(
                                    conversationId,
                                    "Model returned no answer content.",
                                    ERROR_TYPE,
                                    "empty_completion"
                            )));

                    return Flux.concat(
                            streamContent,
                            Flux.just(buildFinishChunkEvent(completionId, responseModel, conversationId, "stop"))
                    );
                })
                .doOnComplete(() -> cacheConversationRound(userId, conversationId, userMessage, assistantReplyBuilder.toString()))
                .onErrorResume(ex -> {
                    Throwable rootCause = unwrap(ex);
                    long elapsedMs = Duration.ofNanos(System.nanoTime() - streamStartNs).toMillis();
                    if (rootCause instanceof ToolIdleTimeoutException) {
                        log.warn("AI tool progress timeout, conversationId={}, elapsedMs={}, reason={}",
                                conversationId, elapsedMs, rootCause.getMessage());
                        return Flux.just(buildErrorEvent(
                                conversationId,
                                "Tool execution timed out after 30 seconds without progress.",
                                ERROR_TYPE,
                                "tool_timeout"
                        ));
                    }
                    if (rootCause instanceof TimeoutException) {
                        log.warn("AI stream timeout, conversationId={}, elapsedMs={}, reason={}",
                                conversationId, elapsedMs, rootCause.getMessage());
                        return Flux.just(buildErrorEvent(
                                conversationId,
                                "Streaming answer timed out.",
                                ERROR_TYPE,
                                "completion_timeout"
                        ));
                    }
                    log.warn("AI stream failed, conversationId={}, elapsedMs={}, reason={}",
                            conversationId, elapsedMs, rootCause.getMessage(), rootCause);
                    return Flux.just(buildErrorEvent(
                            conversationId,
                            "Streaming answer failed.",
                            ERROR_TYPE,
                            "completion_failed"
                    ));
                });

        return Flux.merge(
                        Flux.concat(initialStream, progressSink.asFlux(), finalAnswerStream),
                        titleStream
                )
                .concatWith(Mono.just(buildDoneEvent()))
                .doOnComplete(() -> {
                    long elapsedMs = Duration.ofNanos(System.nanoTime() - streamStartNs).toMillis();
                    log.info("AI chat stream completed, conversationId={}, elapsedMs={}", conversationId, elapsedMs);
                });
    }

    private ConversationSession prepareConversationSession(ChatRequest chatRequest, String userId) {
        String conversationId = trimToNull(chatRequest.getConversationId());
        boolean isNew = conversationId == null;

        if (isNew) {
            long currentConversations = conversationMemoryCacheService.getConversationCount(userId);
            if (currentConversations >= limitConfig.getMaxConversationsPerUser()) {
                return ConversationSession.error(Flux.just(
                        buildErrorEvent(null, "Conversation limit exceeded.", ERROR_TYPE, "conversation_limit"),
                        buildDoneEvent()
                ));
            }
            String newConversationId = UUID.randomUUID().toString();
            Conversation conversation = new Conversation();
            conversation.setUserId(userId);
            conversation.setConversationId(newConversationId);
            conversation.setTitle(DEFAULT_TITLE);
            conversationMapper.insert(conversation);
            conversationMemoryCacheService.initializeConversation(userId, newConversationId, DEFAULT_TITLE);
            return ConversationSession.success(newConversationId, true);
        }

        if (!isConversationOwnedByCurrentUser(conversationId)) {
            return ConversationSession.error(Flux.just(
                    buildErrorEvent(conversationId, "Conversation not found or not accessible.", ERROR_TYPE, "conversation_not_found"),
                    buildDoneEvent()
            ));
        }

        long currentRounds = conversationMemoryCacheService.getRoundCount(userId, conversationId);
        if (currentRounds + 1L > limitConfig.getMaxRoundsPerConversation()) {
            return ConversationSession.error(Flux.just(
                    buildErrorEvent(conversationId, "Conversation round limit exceeded.", ERROR_TYPE, "conversation_round_limit"),
                    buildDoneEvent()
            ));
        }

        return ConversationSession.success(conversationId, false);
    }

    private void cacheConversationRound(String userId, String conversationId, String userMessage, String assistantMessage) {
        if (assistantMessage == null || assistantMessage.isBlank()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        conversationMemoryCacheService.appendMessages(userId, conversationId, List.of(
                ChatMessageVO.builder().role("user").content(userMessage).timestamp(now).build(),
                ChatMessageVO.builder().role("assistant").content(assistantMessage).timestamp(now).build()
        ));
    }

    private ServerSentEvent<String> buildRoleChunkEvent(String completionId,
                                                        String model,
                                                        String conversationId,
                                                        String title,
                                                        String role) {
        return buildChunkEvent(
                completionId,
                model,
                conversationId,
                title,
                OpenAiChatCompletionChunkVO.Delta.builder().role(role).build(),
                null
        );
    }

    private ServerSentEvent<String> buildMetaChunkEvent(String completionId,
                                                        String model,
                                                        String conversationId,
                                                        String title) {
        return buildChunkEvent(
                completionId,
                model,
                conversationId,
                title,
                OpenAiChatCompletionChunkVO.Delta.builder().build(),
                null
        );
    }

    private ServerSentEvent<String> buildReasoningChunkEvent(String completionId,
                                                             String model,
                                                             String conversationId,
                                                             String title,
                                                             String reasoning) {
        return buildChunkEvent(
                completionId,
                model,
                conversationId,
                title,
                OpenAiChatCompletionChunkVO.Delta.builder().reasoning(reasoning).build(),
                null
        );
    }

    private ServerSentEvent<String> buildContentChunkEvent(String completionId,
                                                           String model,
                                                           String conversationId,
                                                           String content) {
        return buildChunkEvent(
                completionId,
                model,
                conversationId,
                null,
                OpenAiChatCompletionChunkVO.Delta.builder().content(content).build(),
                null
        );
    }

    private ServerSentEvent<String> buildFinishChunkEvent(String completionId,
                                                          String model,
                                                          String conversationId,
                                                          String finishReason) {
        return buildChunkEvent(
                completionId,
                model,
                conversationId,
                null,
                OpenAiChatCompletionChunkVO.Delta.builder().build(),
                finishReason
        );
    }

    private ServerSentEvent<String> buildChunkEvent(String completionId,
                                                    String model,
                                                    String conversationId,
                                                    String title,
                                                    OpenAiChatCompletionChunkVO.Delta delta,
                                                    String finishReason) {
        OpenAiChatCompletionChunkVO payload = OpenAiChatCompletionChunkVO.builder()
                .id(completionId)
                .object(CHUNK_OBJECT)
                .created(Instant.now().getEpochSecond())
                .model(model)
                .conversationId(conversationId)
                .title(title)
                .choices(List.of(
                        OpenAiChatCompletionChunkVO.Choice.builder()
                                .index(0)
                                .delta(delta)
                                .finishReason(finishReason)
                                .build()
                ))
                .build();
        return ServerSentEvent.<String>builder(serialize(payload)).build();
    }

    private ServerSentEvent<String> buildErrorEvent(String conversationId,
                                                    String message,
                                                    String type,
                                                    String code) {
        OpenAiErrorResponseVO payload = OpenAiErrorResponseVO.builder()
                .conversationId(conversationId)
                .error(OpenAiErrorResponseVO.ErrorDetail.builder()
                        .message(message)
                        .type(type)
                        .code(code)
                        .build())
                .build();
        return ServerSentEvent.<String>builder(serialize(payload)).build();
    }

    private ServerSentEvent<String> buildDoneEvent() {
        return ServerSentEvent.<String>builder("[DONE]").build();
    }

    private <T> CompletableFuture<T> applyToolIdleTimeout(CompletableFuture<T> reasoningTask,
                                                          AtomicLong lastProgressAtMs,
                                                          AtomicBoolean toolInvoked,
                                                          String conversationId) {
        CompletableFuture<T> idleTimeoutFuture = new CompletableFuture<>();
        ScheduledFuture<?> watchdogFuture = aiWatchdogScheduler.scheduleAtFixedRate(() -> {
            if (reasoningTask.isDone() || idleTimeoutFuture.isDone()) {
                return;
            }
            if (!toolInvoked.get()) {
                return;
            }
            long idleMillis = System.currentTimeMillis() - lastProgressAtMs.get();
            if (idleMillis >= 30_000) {
                boolean timeoutSet = idleTimeoutFuture.completeExceptionally(
                        new ToolIdleTimeoutException("conversationId=" + conversationId + ", idleMs=" + idleMillis));
                if (timeoutSet) {
                    reasoningTask.cancel(true);
                }
            }
        }, 1, 1, TimeUnit.SECONDS);
        return reasoningTask
                .applyToEither(idleTimeoutFuture, value -> value)
                .whenComplete((result, ex) -> watchdogFuture.cancel(true));
    }

    private Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private String generateTitle(String message) {
        return titleClient.prompt()
                .system(AiPromptConstant.TITLE_PROMPT)
                .user(message)
                .call()
                .content();
    }

    private String buildToolPrompt() {
        return AiPromptConstant.GREENHOUSE_TOOL_CALL_PROMPT + """

                Return the final result as JSON only.
                JSON schema:
                {
                  "intent": "string",
                  "summary": "string",
                  "toolUsed": ["string"],
                  "toolResultDigest": "string",
                  "metadata": {}
                }
                If a field is unknown, use an empty string, empty array, or empty object.
                Do not wrap the JSON in markdown.
                """;
    }

    private String buildAnswerPrompt(String reasoningPayload) {
        return AiPromptConstant.GREENHOUSE_HELPER_PROMPT + "\n\nStructured reasoning result:\n" + reasoningPayload;
    }

    private AiReasoningResultVO parseReasoningResult(String content) {
        if (content == null || content.isBlank()) {
            return AiReasoningResultVO.builder().raw(content).build();
        }
        try {
            AiReasoningResultVO parsed = objectMapper.readValue(content, AiReasoningResultVO.class);
            parsed.setRaw(content);
            return parsed;
        } catch (JsonProcessingException ex) {
            log.warn("Failed to parse AI reasoning result as JSON, fallback to raw text. reason={}", ex.getMessage());
            return AiReasoningResultVO.builder()
                    .summary(content)
                    .toolResultDigest(content)
                    .raw(content)
                    .build();
        }
    }

    private boolean hasReasoningContent(AiReasoningResultVO reasoningResult) {
        return hasText(reasoningResult.getRaw())
                || hasText(reasoningResult.getSummary())
                || hasText(reasoningResult.getToolResultDigest());
    }

    private String serializeReasoningResult(AiReasoningResultVO reasoningResult) {
        try {
            return objectMapper.writeValueAsString(reasoningResult);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize reasoning result, fallback to raw text. reason={}", ex.getMessage());
            return reasoningResult.getRaw();
        }
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize SSE payload", ex);
        }
    }

    private String normalizeProgressMessage(String message) {
        String raw = trimToNull(message);
        if (raw == null) {
            return null;
        }
        if (raw.startsWith("[TOOL]")) {
            raw = trimToNull(raw.substring(6));
        }
        return raw;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean isConversationOwnedByCurrentUser(String conversationId) {
        Long count = conversationMapper.countByConversationIdAndUserId(conversationId, UserContext.getUserId());
        return count != null && count > 0;
    }

    private record ConversationSession(String conversationId,
                                       boolean isNew,
                                       Flux<ServerSentEvent<String>> errorFlux) {
        private static ConversationSession success(String conversationId, boolean isNew) {
            return new ConversationSession(conversationId, isNew, null);
        }

        private static ConversationSession error(Flux<ServerSentEvent<String>> errorFlux) {
            return new ConversationSession(null, false, errorFlux);
        }
    }

    private static final class ToolIdleTimeoutException extends RuntimeException {
        private ToolIdleTimeoutException(String message) {
            super(message);
        }
    }
}
