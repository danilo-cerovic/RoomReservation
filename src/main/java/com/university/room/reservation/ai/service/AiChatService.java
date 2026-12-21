package com.university.room.reservation.ai.service;

import com.university.room.reservation.ai.dto.AiChatResponse;
import com.university.room.reservation.ai.request.AiChatRequest;

public interface AiChatService {

    AiChatResponse chat(AiChatRequest request, String username);

}
