package com.university.room.reservation.ai.knowledge;

import com.university.room.reservation.ai.agent.ReservationAgent;
import com.university.room.reservation.ai.dto.AiTokenUsage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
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
                .thenReturn(new ReservationAgent.KnowledgeAnswer("RAG", List.of(), ragChat, embedding, List.of(), "sent chunks"));
        when(agent.evaluateKnowledge(anyString(), anyString(), eq(KnowledgeMode.FULL_CONTEXT)))
                .thenReturn(new ReservationAgent.KnowledgeAnswer("Full context", List.of(overlap), fullContextChat, null, List.of(), "all guides"));

        var judge = mock(KnowledgeJudge.class);
        var pass = new KnowledgeJudge.Judgment(KnowledgeJudge.Verdict.PASS, "OK", List.of(), List.of(), ragChat);
        var partial = new KnowledgeJudge.Judgment(KnowledgeJudge.Verdict.PARTIAL, "Missing", List.of("fact"), List.of(), null);
        var error = new KnowledgeJudge.Judgment(KnowledgeJudge.Verdict.ERROR, "Error", List.of(), List.of(), null);
        when(judge.evaluate(anyString(), anyString(), eq("RAG"), eq("sent chunks"))).thenReturn(partial, error, pass);
        when(judge.evaluate(anyString(), anyString(), eq("Full context"), eq("all guides"))).thenReturn(pass);
        var report = new KnowledgeEvalService(agent, judge).run(true);

        assertThat(report.summary().scenarioCount()).isEqualTo(22);
        var ragSummary = report.summary().rag();
        assertThat(ragSummary.graded()).isEqualTo(21);
        assertThat(ragSummary.partial()).isEqualTo(1);
        assertThat(ragSummary.errors()).isEqualTo(1);
        assertThat(ragSummary.passRatePercent()).isEqualTo(95.2);
        assertThat(ragSummary.reviewIds()).containsExactly("time-slots", "touching-reservations");
        assertThat(ragSummary.reportedJudgeTokens()).isEqualTo(40600);
        assertThat(report.summary().fullContext().passed()).isEqualTo(22);
        assertThat(report.summary().fullContext().reviewIds()).isEmpty();
        assertThat(report.scenarios()).hasSize(22);
        assertThat(report.scenarios()).filteredOn(scenario -> scenario.id().equals("back-to-back-and-time-alignment"))
                .singleElement().satisfies(scenario -> {
                    assertThat(scenario.expectedSources()).containsExactly(overlap,
                            "resavanje-cestih-problema.md § Termin nije prihvaćen pri kreiranju rezervacije");
                });
        assertThat(report.scenarios()).last().satisfies(scenario -> {
            assertThat(scenario.id()).isEqualTo("declined-no-availability-guarantee");
            assertThat(scenario.expectedSources()).containsExactly("korisnicki-prirucnik.md § Kapacitet i zauzetost sale");
        });
        assertThat(report.scenarios()).extracting(KnowledgeEvalService.ScenarioResult::id).doesNotHaveDuplicates();
        var sources = new KnowledgeDocuments(".").load().stream().map(KnowledgeChunk::sourceLabel).toList();
        assertThat(report.scenarios()).allSatisfy(scenario -> {
            assertThat(sources).containsAll(scenario.expectedSources());
            assertThat(scenario.fullContext().diagnostics()).isNull();
            assertThat(scenario.rag().diagnostics().expectedSources()).hasSize(scenario.expectedSources().size())
                    .allSatisfy(source -> assertThat(source.expectedSourceRank()).isNull());
        });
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
        verify(agent, times(report.scenarios().size())).evaluateKnowledge(anyString(), ragQuestions.capture(), eq(KnowledgeMode.RAG));
        verify(agent, times(report.scenarios().size())).evaluateKnowledge(anyString(), fullContextQuestions.capture(), eq(KnowledgeMode.FULL_CONTEXT));
        assertThat(ragQuestions.getAllValues()).containsExactlyElementsOf(fullContextQuestions.getAllValues());
    }

    @Test
    void reportsSixthSourceWithoutIncludingItInTheFiveSectionsSentToTheModel() {
        var index = mock(KnowledgeIndex.class);
        var embeddings = mock(org.springframework.ai.embedding.EmbeddingModel.class);
        float[] vector = {1f};
        when(embeddings.embedForResponse(List.of("question"))).thenReturn(new org.springframework.ai.embedding.EmbeddingResponse(
                List.of(new org.springframework.ai.embedding.Embedding(vector, 0))));
        var matches = java.util.stream.IntStream.rangeClosed(1, 6)
                .mapToObj(i -> new KnowledgeMatch(new KnowledgeChunk("korisnicki-prirucnik.md", i,
                        i == 6 ? "Preklapanje termina" : "Heading " + i, "Content " + i), 1.0 - i * 0.1))
                .toList();
        when(index.search(vector, 20)).thenReturn(matches);
        var service = new KnowledgeService(mock(KnowledgeDocuments.class), index, embeddings, 5);
        var context = service.evaluationContext(KnowledgeMode.RAG, "question", "eval");
        assertThat(context.sources()).hasSize(5);
        assertThat(context.text()).doesNotContain("Content 6");
        var agent = mock(ReservationAgent.class);
        when(agent.evaluateKnowledge(anyString(), anyString(), eq(KnowledgeMode.RAG)))
                .thenReturn(new ReservationAgent.KnowledgeAnswer("RAG", context.sources(), null, null, context.rankedMatches(), "sent chunks"));
        when(agent.evaluateKnowledge(anyString(), anyString(), eq(KnowledgeMode.FULL_CONTEXT)))
                .thenReturn(new ReservationAgent.KnowledgeAnswer("Full", List.of(), null, null, List.of(), "all guides"));
        var judge = mock(KnowledgeJudge.class);
        var report = new KnowledgeEvalService(agent, judge).run(false);
        verifyNoInteractions(judge);
        assertThat(report.summary().rag().passRatePercent()).isNull();
        assertThat(report.summary().rag().expectedSources()).isEqualTo(23);
        assertThat(report.summary().rag().foundSources()).isZero();
        var rag = report.scenarios().stream().filter(s -> s.id().equals("touching-reservations"))
                .findFirst().orElseThrow().rag();
        assertThat(rag.missingExpectedSources()).containsExactly(matches.get(5).chunk().sourceLabel());
        assertThat(rag.diagnostics().expectedSources()).containsExactly(
                new KnowledgeEvalService.SourceRank(matches.get(5).chunk().sourceLabel(), 6, matches.get(5).similarity()));
    }
}
