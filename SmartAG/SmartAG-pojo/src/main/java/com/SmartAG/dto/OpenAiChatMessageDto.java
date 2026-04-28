package com.SmartAG.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenAiChatMessageDto {

    private String role;

    private Object content;

    @JsonIgnore
    public String extractText() {
        if (content == null) {
            return null;
        }
        if (content instanceof CharSequence text) {
            return text.toString();
        }
        if (content instanceof Map<?, ?> map) {
            return textFromMap(map);
        }
        if (!(content instanceof Iterable<?> iterable)) {
            return String.valueOf(content);
        }

        StringBuilder builder = new StringBuilder();
        for (Object part : iterable) {
            String text = extractTextFromPart(part);
            if (text == null || text.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append('\n');
            }
            builder.append(text.trim());
        }
        return builder.isEmpty() ? null : builder.toString();
    }

    private String extractTextFromPart(Object part) {
        if (part == null) {
            return null;
        }
        if (part instanceof CharSequence text) {
            return text.toString();
        }
        if (part instanceof Map<?, ?> map) {
            return textFromMap(map);
        }
        return String.valueOf(part);
    }

    private String textFromMap(Map<?, ?> map) {
        Object text = map.get("text");
        if (text instanceof CharSequence textValue) {
            return textValue.toString();
        }
        Object inputText = map.get("input_text");
        if (inputText instanceof CharSequence inputTextValue) {
            return inputTextValue.toString();
        }
        return null;
    }
}
