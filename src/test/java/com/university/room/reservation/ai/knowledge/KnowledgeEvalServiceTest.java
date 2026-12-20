package com.university.room.reservation.ai.knowledge;

import com.university.room.reservation.ai.agent.ReservationAgent;
import com.university.room.reservation.ai.dto.AiTokenUsage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KnowledgeEvalServiceTest {

    @Test
    void comparesTheSameQuestionsWithIsolatedAttemptsAndSeparateUsage() {
        ReservationAgent agent = mock(ReservationAgent.class);
        String overlap = "korisnicki-prirucnik.md § Preklapanje termina";
        AiTokenUsage ragChat = new AiTokenUsage(2000, 30, 2030);
        AiTokenUsage embedding = new AiTokenUsage(18, 0, 18);
        AiTokenUsage fullContextChat = new AiTokenUsage(5000, 40, 5040);
        when(agent.evaluateKnowledge(anyString(), anyString(), eq(KnowledgeMode.RAG)))
                .thenReturn(new ReservationAgent.KnowledgeAnswer("RAG", List.of(), ragChat, embedding));
        when(agent.evaluateKnowledge(anyString(), anyString(), eq(KnowledgeMode.FULL_CONTEXT)))
                .thenReturn(new ReservationAgent.KnowledgeAnswer("Full context", List.of(overlap), fullContextChat, null));

        var report = new KnowledgeEvalService(agent).run();

        assertThat(report.scenarios()).hasSize(5);
        assertThat(report.scenarios()).filteredOn(scenario -> scenario.id().equals("touching-reservations"))
                .singleElement().satisfies(scenario -> {
                    assertThat(scenario.rag().missingExpectedSources()).containsExactly(overlap);
                    assertThat(scenario.rag().embeddingUsage()).isEqualTo(embedding);
                    assertThat(scenario.fullContext().missingExpectedSources()).isEmpty();
                    assertThat(scenario.fullContext().embeddingUsage()).isNull();
                    assertThat(scenario.chatInputTokensSaved()).isEqualTo(3000);
                    assertThat(scenario.rag().conversationId()).isNotEqualTo(scenario.fullContext().conversationId());
                });
        ArgumentCaptor<String> ragQuestions = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> fullContextQuestions = ArgumentCaptor.forClass(String.class);
        verify(agent, times(5)).evaluateKnowledge(anyString(), ragQuestions.capture(), eq(KnowledgeMode.RAG));
        verify(agent, times(5)).evaluateKnowledge(anyString(), fullContextQuestions.capture(), eq(KnowledgeMode.FULL_CONTEXT));
        assertThat(ragQuestions.getAllValues()).containsExactlyElementsOf(fullContextQuestions.getAllValues());
    }
}
