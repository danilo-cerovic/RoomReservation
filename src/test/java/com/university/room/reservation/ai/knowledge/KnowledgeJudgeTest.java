package com.university.room.reservation.ai.knowledge;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KnowledgeJudgeTest {

    private final ChatModel model = mock(ChatModel.class);
    private final KnowledgeJudge judge = new KnowledgeJudge(model);

    @Test
    void rejectsUnsupportedGuaranteeEvenWhenCoreAnswerIsCorrect() {
        when(model.call(any(Prompt.class))).thenReturn(response("""
                {"verdict":"PASS","reason":"Nepotkrepljena garancija","missingFacts":[],
                 "unsupportedClaims":["Sala ce biti slobodna."]}
                """));
        var result = judge.evaluate("Da li je termin zauzet?", "PENDING blokira termin.",
                "Zauzet je. Posle odbijanja sala ce biti slobodna.", "PENDING blokira termin.");
        assertThat(result.verdict()).isEqualTo(KnowledgeJudge.Verdict.FAIL);
        assertThat(result.unsupportedClaims()).hasSize(1);
    }

    @Test
    void invalidOutputDoesNotPreventNextGrade() {
        when(model.call(any(Prompt.class))).thenReturn(response("invalid"), response("""
                {"verdict":"PASS","reason":"Potpuno","missingFacts":[],"unsupportedClaims":[]}
                """));
        assertThat(judge.evaluate("Q", "A", "A", "guide").verdict()).isEqualTo(KnowledgeJudge.Verdict.ERROR);
        assertThat(judge.evaluate("Q", "A", "A", "guide").verdict()).isEqualTo(KnowledgeJudge.Verdict.PASS);
    }

    private ChatResponse response(String content) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(content))));
    }
}
