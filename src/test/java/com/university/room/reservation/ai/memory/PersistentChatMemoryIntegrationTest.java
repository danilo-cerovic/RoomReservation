package com.university.room.reservation.ai.memory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.room.reservation.MySqlTestConfiguration;
import com.university.room.reservation.ai.agent.ReservationAgent;
import com.university.room.reservation.ai.context.AiConversationContext;
import com.university.room.reservation.ai.request.AiChatRequest;
import com.university.room.reservation.ai.service.impl.AiChatServiceImpl;
import com.university.room.reservation.exception.ResourceNotFoundException;
import com.university.room.reservation.model.AiConversation;
import com.university.room.reservation.repository.AiConversationHistoryMessageRepository;
import com.university.room.reservation.repository.AiConversationRepository;
import com.university.room.reservation.repository.AiConversationMessageRepository;
import com.university.room.reservation.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = "spring.ai.openai.api-key=test")
@Import(MySqlTestConfiguration.class)
class PersistentChatMemoryIntegrationTest {

    @Autowired
    private JpaConversationHistoryService historyService;

    @Autowired
    private JpaChatMemoryRepository memoryRepository;

    @Autowired
    private AiConversationRepository conversationRepository;

    @Autowired
    private AiConversationMessageRepository memoryMessageRepository;

    @Autowired
    private AiConversationHistoryMessageRepository historyMessageRepository;

    @Autowired
    private AiConversationContext conversationContext;

    @Autowired
    private UserRepository userRepository;

    private String conversationId;

    @AfterEach
    void cleanUp() {
        if (conversationId != null) {
            memoryRepository.deleteByConversationId(conversationId);
        }
        conversationContext.clear();
    }

    @Test
    void newChatMemoryInstanceLoadsMessagesPersistedByPreviousInstance() {
        conversationId = "persistence-test-" + UUID.randomUUID();
        Long userId = userRepository.findByUsername("Pera").orElseThrow().getId();
        conversationRepository.createIfAbsent(conversationId, userId);
        List<Message> messages = List.of(
                new UserMessage("Želim da testiram trajnu memoriju."),
                new AssistantMessage("Memorija je sačuvana u bazi.")
        );

        ChatMemory firstMemory = newMemoryInstance();
        firstMemory.add(conversationId, messages);

        ChatMemory secondMemory = newMemoryInstance();
        List<Message> loadedMessages = secondMemory.get(conversationId);

        assertThat(loadedMessages)
                .extracting(Message::getText)
                .containsExactly(
                        "Želim da testiram trajnu memoriju.",
                        "Memorija je sačuvana u bazi."
                );

        AiConversation conversation = conversationRepository.findByConversationId(conversationId)
                .orElseThrow();

        assertThat(memoryMessageRepository.findByConversationOrderBySequenceNumberAsc(conversation))
                .hasSize(2);
        assertThat(historyMessageRepository.findByConversationOrderBySequenceNumberAsc(conversation))
                .hasSize(2);
    }

    @Test
    void onlyTheOwningUserCanContinueAConversation() {
        conversationId = "ownership-test-" + UUID.randomUUID();
        ReservationAgent agent = mock(ReservationAgent.class);
        AiChatServiceImpl chatService = new AiChatServiceImpl(
                agent, userRepository, conversationContext, conversationRepository);
        AiChatRequest request = new AiChatRequest();
        request.setConversationId(conversationId);
        request.setMessage("Tražim salu.");

        chatService.chat(request, "Pera");
        assertThatThrownBy(() -> chatService.chat(request, "Mika"))
                .isInstanceOf(ResourceNotFoundException.class);
        chatService.chat(request, "Pera");

        verify(agent, times(2)).chat(conversationId, request.getMessage());
        verifyNoMoreInteractions(agent);
    }

    @Test
    void chatResponseContainsOnlyTheDraftPreparedInThatTurn() throws Exception {
        conversationId = "draft-response-test-" + UUID.randomUUID();
        String draftId = UUID.randomUUID().toString();
        ReservationAgent agent = mock(ReservationAgent.class);
        AiChatServiceImpl chatService = new AiChatServiceImpl(
                agent, userRepository, conversationContext, conversationRepository);
        AiChatRequest request = new AiChatRequest();
        request.setConversationId(conversationId);
        request.setMessage("Pripremi sastanak.");

        when(agent.chat(conversationId, request.getMessage())).thenAnswer(invocation -> {
            conversationContext.setPreparedDraftId(draftId);
            return "Predlog je spreman.";
        });
        when(agent.chat(conversationId, "Hvala.")).thenReturn("Nema na čemu.");

        ObjectMapper mapper = new ObjectMapper();
        var prepared = mapper.readTree(mapper.writeValueAsString(chatService.chat(request, "Pera")));
        assertThat(prepared.path("message").asText()).isEqualTo("Predlog je spreman.");
        assertThat(prepared.path("draft").path("id").asText()).isEqualTo(draftId);

        request.setMessage("Hvala.");
        var followUp = mapper.readTree(mapper.writeValueAsString(chatService.chat(request, "Pera")));
        assertThat(followUp.path("message").asText()).isEqualTo("Nema na čemu.");
        assertThat(followUp.path("draft").isNull()).isTrue();
    }

    private ChatMemory newMemoryInstance() {
        ChatMemory windowMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(memoryRepository)
                .maxMessages(20)
                .build();

        return new PersistentChatMemory(historyService, windowMemory);
    }
}
