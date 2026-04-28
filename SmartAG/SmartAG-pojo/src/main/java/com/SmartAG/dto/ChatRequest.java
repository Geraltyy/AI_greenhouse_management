package com.SmartAG.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ChatRequest {

    @JsonAlias("conversation_id")
    private String conversationId;

    private String model;

    private Boolean stream;

    @JsonAlias("max_tokens")
    private Integer maxTokens;

    private Double temperature;

    private List<OpenAiChatMessageDto> messages;

    // Legacy field kept for backward compatibility.
    private String message;

    @JsonIgnore
    public boolean isStreamEnabled() {
        return stream == null || stream;
    }

    @JsonIgnore
    public String resolveUserMessage() {
        if (messages != null) {
            for (int i = messages.size() - 1; i >= 0; i--) {
                OpenAiChatMessageDto item = messages.get(i);
                if (item == null || !isUserRole(item.getRole())) {
                    continue;
                }
                String extracted = trimToNull(item.extractText());
                if (extracted != null) {
                    return extracted;
                }
            }
        }
        return trimToNull(message);
    }

    @AssertTrue(message = "messages or message must include a non-empty user content")
    @JsonIgnore
    public boolean hasUserMessage() {
        return resolveUserMessage() != null;
    }

    @AssertTrue(message = "latest user message length must be less than or equal to 4000")
    @JsonIgnore
    public boolean isUserMessageLengthValid() {
        String userMessage = resolveUserMessage();
        return userMessage == null || userMessage.length() <= 4000;
    }

    private boolean isUserRole(String role) {
        return role != null && "user".equalsIgnoreCase(role.trim());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
