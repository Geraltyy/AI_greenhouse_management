package com.SmartAG.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation {
    private Long id;
    private String userId;
    private String conversationId;
    private String title;
    private Integer isVisible;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
