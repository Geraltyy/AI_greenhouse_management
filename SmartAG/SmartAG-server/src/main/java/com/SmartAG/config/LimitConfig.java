package com.SmartAG.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@ConfigurationProperties(prefix = "spring.ai.limit")
@Component
@NoArgsConstructor
@Getter
@Setter
public class LimitConfig {
    private int maxConversationsPerUser = 100;
    private int maxRoundsPerConversation = 200;
    private int maxMemoryMessages = 30;
}
