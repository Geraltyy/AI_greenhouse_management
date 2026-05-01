package com.SmartAG.mapper;

import com.SmartAG.vo.ChatMessageVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMemoryMapper {

    @Select("""
            SELECT
                CASE WHEN type = 'USER' THEN 'user' ELSE 'assistant' END AS role,
                content,
                `timestamp`
            FROM SPRING_AI_CHAT_MEMORY
            WHERE conversation_id = #{conversationId}
              AND type IN ('USER', 'ASSISTANT')
            ORDER BY `timestamp` ASC
            """)
    List<ChatMessageVO> findConversationMessages(String conversationId);

    @Select("SELECT COUNT(1) FROM SPRING_AI_CHAT_MEMORY WHERE conversation_id = #{conversationId}")
    long countByConversationId(String conversationId);

    @Select("SELECT COUNT(1) FROM SPRING_AI_CHAT_MEMORY WHERE conversation_id = #{conversationId} AND type = 'USER'")
    long countRoundsByConversationId(String conversationId);

    @Select("""
            SELECT role, content, `timestamp`
            FROM (
                SELECT
                    CASE WHEN type = 'USER' THEN 'user' ELSE 'assistant' END AS role,
                    content,
                    `timestamp`
                FROM SPRING_AI_CHAT_MEMORY
                WHERE conversation_id = #{conversationId}
                  AND type IN ('USER', 'ASSISTANT')
                ORDER BY `timestamp` DESC
                LIMIT #{limit}
            ) t
            ORDER BY `timestamp` ASC
            """)
    List<ChatMessageVO> findRecentConversationMessages(@Param("conversationId") String conversationId,
                                                       @Param("limit") int limit);
}
