package com.SmartAG.config;

import com.SmartAG.constant.AiModelConstant;
import com.SmartAG.service.aitools.GreenhouseAiTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.ToolCallAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatConfig {

    private final LimitConfig limitConfig;

    public ChatConfig(LimitConfig limitConfig) {
        this.limitConfig = limitConfig;
    }

    // ==================== ToolCallAdvisor（1.1.2 多轮工具必备） ====================
    @Bean
    public ToolCallAdvisor toolCallAdvisor() {
        return ToolCallAdvisor.builder().build();   // 自动处理多轮工具调用
    }

    // ==================== 工具调用客户端 ====================
    @Bean("chatClient")
    public ChatClient chatClient(ChatModel chatModel,
                                 ToolCallAdvisor toolCallAdvisor,
                                 GreenhouseAiTools greenhouseAiTools) {

        return ChatClient.builder(chatModel)
                .defaultOptions(
                        DeepSeekChatOptions.builder()
                                .model(AiModelConstant.REASONING_MODEL)
                                .build()
                )
                .defaultAdvisors(
                        toolCallAdvisor            // 多轮工具
                )
                .defaultTools(greenhouseAiTools)   // 工具类
                .build();
    }

    // ==================== 最终流式聊天客户端 ====================
    @Bean("streamChatClient")
    public ChatClient streamChatClient(ChatModel chatModel,
                                       JdbcChatMemoryRepository memoryRepo) {

        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(memoryRepo)
                .maxMessages(limitConfig.getMaxMemoryMessages())
                .build();

        return ChatClient.builder(chatModel)
                .defaultOptions(
                        DeepSeekChatOptions.builder()
                                .model(AiModelConstant.CHAT_MODEL)
                                .build()
                )
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();
    }

    // ==================== 标题生成客户端 ====================
    @Bean("titleClient")
    public ChatClient titleClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultOptions(
                        DeepSeekChatOptions.builder()
                                .model(AiModelConstant.TITLE_MODEL)
                                .temperature(0.2)
                                .maxTokens(40)
                                .build()
                )
                .build();
    }
}
