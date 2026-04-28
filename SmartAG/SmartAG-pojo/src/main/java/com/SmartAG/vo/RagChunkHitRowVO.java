package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagChunkHitRowVO {

    private Long documentId;
    private String docCode;
    private String title;
    private String category;
    private Integer chunkNo;
    private String chunkText;
    private BigDecimal finalScore;
    private BigDecimal vectorScore;
    private BigDecimal ftsScore;
    private String documentMetadataText;
    private String chunkMetadataText;
}
