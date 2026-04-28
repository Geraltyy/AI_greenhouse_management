package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiStreamEventVO {
    private String type;
    private String conversationId;
    private String title;
    private String phase;
    private String content;
    private String code;
    private String message;
    private String traceId;
    private String messageId;
    private Long timestamp;
    private Map<String, Object> data;
}
