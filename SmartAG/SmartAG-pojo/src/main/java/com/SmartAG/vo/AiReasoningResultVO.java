package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiReasoningResultVO {
    private String intent;
    private String summary;
    private List<String> toolUsed;
    private String toolResultDigest;
    private Map<String, Object> metadata;
    private String raw;
}
