package com.SmartAG.service.impl;

import com.SmartAG.mapper.rag.RagKnowledgeMapper;
import com.SmartAG.properties.RagProperties;
import com.SmartAG.service.RagKnowledgeService;
import com.SmartAG.vo.RagChunkHitRowVO;
import com.SmartAG.vo.RagChunkHitVO;
import com.SmartAG.vo.RagSearchResultVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class RagKnowledgeServiceImpl implements RagKnowledgeService {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
    private static final TypeReference<List<Double>> EMBEDDING_TYPE = new TypeReference<>() {};

    private final RagKnowledgeMapper ragKnowledgeMapper;
    private final RagProperties ragProperties;
    private final RestTemplate ragRestTemplate;
    private final ObjectMapper objectMapper;

    public RagKnowledgeServiceImpl(RagKnowledgeMapper ragKnowledgeMapper,
                                   RagProperties ragProperties,
                                   @Qualifier("ragRestTemplate") RestTemplate ragRestTemplate,
                                   ObjectMapper objectMapper) {
        this.ragKnowledgeMapper = ragKnowledgeMapper;
        this.ragProperties = ragProperties;
        this.ragRestTemplate = ragRestTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public RagSearchResultVO search(String query, String category, Integer topK) {
        validateConfig();
        String normalizedQuery = query.trim();
        String normalizedCategory = normalize(category);
        int limit = resolveTopK(topK);
        String vectorLiteral = toPgVectorLiteral(fetchEmbedding(normalizedQuery));

        List<RagChunkHitVO> hits = ragKnowledgeMapper.selectKnowledgeChunks(
                vectorLiteral,
                normalizedQuery,
                ragProperties.getVectorWeight(),
                ragProperties.getFullTextWeight(),
                ragProperties.getEmbeddingModel(),
                ragProperties.getEmbeddingVersion(),
                normalizedCategory,
                ragProperties.getMinVectorScore(),
                limit
        ).stream().map(this::toHitVo).toList();

        return RagSearchResultVO.builder()
                .query(normalizedQuery)
                .category(normalizedCategory)
                .topK(limit)
                .hitCount(hits.size())
                .embeddingModel(ragProperties.getEmbeddingModel())
                .embeddingVersion(ragProperties.getEmbeddingVersion())
                .hits(hits)
                .build();
    }

    private void validateConfig() {
        if (!ragProperties.isEnabled()) {
            throw new IllegalStateException("RAG is disabled");
        }
        if (!StringUtils.hasText(ragProperties.getDbUrl())
                || !StringUtils.hasText(ragProperties.getDbUsername())
                || !StringUtils.hasText(ragProperties.getDbPassword())) {
            throw new IllegalStateException("RAG database config is incomplete");
        }
        if (!StringUtils.hasText(ragProperties.getEmbeddingApiUrl())
                || !StringUtils.hasText(ragProperties.getEmbeddingApiKey())) {
            throw new IllegalStateException("RAG embedding config is incomplete");
        }
    }

    private List<Double> fetchEmbedding(String query) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ragProperties.getEmbeddingApiKey());
        headers.setContentType(MediaType.APPLICATION_JSON);

        JsonNode body = ragRestTemplate.postForObject(
                ragProperties.getEmbeddingApiUrl(),
                new HttpEntity<>(Map.of(
                        "model", ragProperties.getEmbeddingModel(),
                        "input", List.of(query)
                ), headers),
                JsonNode.class
        );

        if (body == null || !body.has("data") || !body.get("data").isArray() || body.get("data").isEmpty()) {
            throw new IllegalStateException("Embedding API returned empty data");
        }

        JsonNode vectorNode = body.get("data").get(0).get("embedding");
        if (vectorNode == null || !vectorNode.isArray() || vectorNode.isEmpty()) {
            throw new IllegalStateException("Embedding API returned invalid payload");
        }
        return objectMapper.convertValue(vectorNode, EMBEDDING_TYPE);
    }

    private RagChunkHitVO toHitVo(RagChunkHitRowVO row) {
        return RagChunkHitVO.builder()
                .documentId(row.getDocumentId())
                .docCode(row.getDocCode())
                .title(row.getTitle())
                .category(row.getCategory())
                .chunkNo(row.getChunkNo())
                .chunkText(row.getChunkText())
                .finalScore(scale(row.getFinalScore()))
                .vectorScore(scale(row.getVectorScore()))
                .ftsScore(scale(row.getFtsScore()))
                .documentMetadata(readMetadata(row.getDocumentMetadataText()))
                .chunkMetadata(readMetadata(row.getChunkMetadataText()))
                .build();
    }

    private Map<String, Object> readMetadata(String jsonText) {
        if (!StringUtils.hasText(jsonText)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(jsonText, MAP_TYPE);
        } catch (Exception ex) {
            log.warn("Failed to parse RAG metadata", ex);
            return Map.of("raw", jsonText);
        }
    }

    private BigDecimal scale(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private int resolveTopK(Integer topK) {
        if (topK == null || topK <= 0) {
            return ragProperties.getTopK();
        }
        return Math.min(topK, 10);
    }

    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private String toPgVectorLiteral(List<Double> embedding) {
        if (embedding == null || embedding.isEmpty()) {
            throw new IllegalStateException("Embedding vector is empty");
        }
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < embedding.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(BigDecimal.valueOf(embedding.get(i)).stripTrailingZeros().toPlainString());
        }
        builder.append(']');
        return builder.toString();
    }
}
