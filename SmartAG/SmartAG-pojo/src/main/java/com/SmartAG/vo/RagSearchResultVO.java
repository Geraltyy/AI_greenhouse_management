package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagSearchResultVO {

    private String query;
    private String category;
    private Integer topK;
    private Integer hitCount;
    private String embeddingModel;
    private String embeddingVersion;
    private List<RagChunkHitVO> hits;
}
