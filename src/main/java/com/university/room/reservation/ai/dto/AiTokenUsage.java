package com.university.room.reservation.ai.dto;

import org.springframework.ai.chat.metadata.EmptyUsage;
import org.springframework.ai.chat.metadata.Usage;

public record AiTokenUsage(Integer inputTokens, Integer outputTokens, Integer totalTokens) {

    public static AiTokenUsage from(Usage usage) {
        if (usage == null || usage instanceof EmptyUsage) {
            return null;
        }
        return new AiTokenUsage(usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
    }
}
