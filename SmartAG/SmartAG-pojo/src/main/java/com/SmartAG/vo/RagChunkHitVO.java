package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagChunkHitVO {

    private Long documentId;
    private String docCode;
    private String title;
    private String category;
    private Integer chunkNo;
    private String chunkText;
    private BigDecimal finalScore;
    private BigDecimal vectorScore;
    private BigDecimal ftsScore;
    private Map<String, Object> documentMetadata;
    private Map<String, Object> chunkMetadata;
}
