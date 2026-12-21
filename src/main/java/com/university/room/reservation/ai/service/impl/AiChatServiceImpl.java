package com.university.room.reservation.ai.service.impl;

import com.university.room.reservation.ai.agent.ReservationAgent;
import com.university.room.reservation.ai.context.AiConversationContext;
import com.university.room.reservation.ai.dto.AiChatResponse;
import com.university.room.reservation.ai.knowledge.KnowledgeMode;
import com.university.room.reservation.ai.request.AiChatRequest;
import com.university.room.reservation.ai.service.AiChatService;
import com.university.room.reservation.constants.MessageProperties;
import com.university.room.reservation.exception.ResourceNotFoundException;
import com.university.room.reservation.exception.ValidationException;
import com.university.room.reservation.model.AiConversation;
import com.university.room.reservation.model.User;
import com.university.room.reservation.repository.AiConversationRepository;
import com.university.room.reservation.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiChatServiceImpl implements AiChatService {

    private final ReservationAgent reservationAgent;
    private final UserRepository userRepository;
    private final AiConversationContext aiConversationContext;
    private final AiConversationRepository conversationRepository;

    @Override
    public AiChatResponse chat(AiChatRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(MessageProperties.USER_NOT_FOUND));

        String conversationId = request.getConversationId();
        if (conversationId == null || conversationId.isBlank() || conversationId.length() > 255) {
            throw new ValidationException(MessageProperties.AI_CONVERSATION_ID_INVALID);
        }

        conversationRepository.createIfAbsent(conversationId, user.getId());
        String ownedConversationId = conversationRepository.findByConversationIdAndUserId(conversationId, user.getId())
                .map(AiConversation::getConversationId)
                .orElseThrow(() -> new ResourceNotFoundException(MessageProperties.AI_CONVERSATION_NOT_FOUND));

        try {
            aiConversationContext.set(ownedConversationId, user.getId());
            String answer = request.getKnowledgeMode() == null || request.getKnowledgeMode() == KnowledgeMode.NONE
                    ? reservationAgent.chat(ownedConversationId, request.getMessage())
                    : reservationAgent.chat(ownedConversationId, request.getMessage(), request.getKnowledgeMode());
            var draft = aiConversationContext.getPreparedDraftId().map(AiChatResponse.Draft::new).orElse(null);
            return new AiChatResponse(answer, draft);
        } finally {
            aiConversationContext.clear();
        }
    }

}
