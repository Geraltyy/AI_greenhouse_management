package com.SmartAG.mapper;

import com.SmartAG.vo.ChatMessageVO;
import org.apache.ibatis.annotations.Mapper;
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
}
