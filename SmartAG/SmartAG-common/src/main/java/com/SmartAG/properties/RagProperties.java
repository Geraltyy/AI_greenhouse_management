package com.SmartAG.properties;

import com.SmartAG.constant.AiModelConstant;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "smartag.rag")
public class RagProperties {

    private boolean enabled = false;
    private String dbUrl;
    private String dbUsername;
    private String dbPassword;
    private String embeddingApiUrl;
    private String embeddingApiKey;
    private String embeddingModel = AiModelConstant.EMBEDDING_MODEL;
    private String embeddingVersion = "v1";
    private int topK = 5;
    private double minVectorScore = 0.55D;
    private double vectorWeight = 0.75D;
    private double fullTextWeight = 0.25D;
    private int requestTimeoutSeconds = 60;
}
