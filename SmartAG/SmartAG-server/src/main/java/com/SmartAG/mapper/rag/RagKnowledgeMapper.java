package com.SmartAG.mapper.rag;

import com.SmartAG.vo.RagChunkHitRowVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface RagKnowledgeMapper {

    List<RagChunkHitRowVO> selectKnowledgeChunks(@Param("vectorLiteral") String vectorLiteral,
                                                 @Param("query") String query,
                                                 @Param("vectorWeight") double vectorWeight,
                                                 @Param("fullTextWeight") double fullTextWeight,
                                                 @Param("embeddingModel") String embeddingModel,
                                                 @Param("embeddingVersion") String embeddingVersion,
                                                 @Param("category") String category,
                                                 @Param("minVectorScore") double minVectorScore,
                                                 @Param("limit") int limit);
}
