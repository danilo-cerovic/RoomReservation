package com.university.room.reservation.ai.request;

import com.university.room.reservation.ai.knowledge.KnowledgeMode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiChatRequest {

    private String conversationId;

    private String message;
    private KnowledgeMode knowledgeMode = KnowledgeMode.NONE;
}
