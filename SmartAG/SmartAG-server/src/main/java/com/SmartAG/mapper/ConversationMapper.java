package com.SmartAG.mapper;

import com.SmartAG.entity.Conversation;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ConversationMapper {

    @Select("SELECT * FROM conversations WHERE user_id = #{userId} AND is_visible = 1 ORDER BY updated_at DESC")
    List<Conversation> findByUserId(String userId);

    @Insert("INSERT INTO conversations (user_id, conversation_id, title, is_visible) VALUES (#{userId}, #{conversationId}, #{title}, 1)")
    void insert(Conversation conv);

    @Update("UPDATE conversations SET title = #{title}, updated_at = NOW() WHERE conversation_id = #{conversationId}")
    void updateTitle(String conversationId, String title);

    @Select("SELECT conversation_id FROM conversations WHERE conversation_id = #{id}")
    String existsById(String id);

    @Select("SELECT COUNT(1) FROM conversations WHERE conversation_id = #{conversationId} AND user_id = #{userId} AND is_visible = 1")
    Long countByConversationIdAndUserId(String conversationId, String userId);

    @Update("UPDATE conversations SET is_visible = 0, updated_at = NOW() WHERE conversation_id = #{conversationId} AND user_id = #{userId} AND is_visible = 1")
    int hideConversation(String conversationId, String userId);
}
