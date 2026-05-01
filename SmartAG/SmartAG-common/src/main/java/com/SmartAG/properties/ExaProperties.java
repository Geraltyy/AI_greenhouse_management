package com.SmartAG.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "shou-bot.exa")
public class ExaProperties {

    private boolean enabled = false;
    private String apiUrl = "https://api.exa.ai/chat/completions";
    private String apiKey;
    private String model = "exa";
    private int requestTimeoutSeconds = 30;
}
