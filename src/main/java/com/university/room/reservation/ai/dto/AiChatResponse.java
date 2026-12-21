package com.university.room.reservation.ai.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

public record AiChatResponse(String message, @JsonInclude(JsonInclude.Include.ALWAYS) Draft draft) {

    public record Draft(String id) {
    }
}
