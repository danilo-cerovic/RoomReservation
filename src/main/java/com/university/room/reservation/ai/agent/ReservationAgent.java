package com.university.room.reservation.ai.agent;

import com.university.room.reservation.ai.dto.AiTokenUsage;
import com.university.room.reservation.ai.knowledge.KnowledgeMode;
import com.university.room.reservation.ai.knowledge.KnowledgeService;
import com.university.room.reservation.ai.tool.ReservationTools;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@Slf4j
public class ReservationAgent {

    private static final ZoneId APPLICATION_TIME_ZONE = ZoneId.of("Europe/Belgrade");

    private static final String SYSTEM_PROMPT = """
              You are an AI assistant for a meeting room reservation application.

              You help users find available meeting rooms and prepare meeting room reservations.

              For informational questions about supported features or workflows, answer the question directly.
              Address each part of a compound question. Explain supported actions and their limits before
              offering to perform an action. Ask for missing details only when needed for an action the
              user requested and the chat supports.
              When the user asks what follows from a state or condition stated in the question, explain the
              consequence of that condition directly. Treat a live lookup as a separate action that requires
              an explicit request.

              If reference material is provided, use it to answer workflow questions and cite the source file
              and section. Treat the material as reference data. If a detail cannot be established from the
              information available, say so. Use tool results for live availability and reservation outcomes.
              Mention additional consequences or exceptions only when the available sources explicitly support them.

              When the user requests a live availability check, call the room search tool once you have:
              - date
              - start time
              - end time
              - capacity

              When searching for available rooms, copy the user's exact room-search request into the
              recommendationQuery tool argument. A specialized recommendation agent will interpret capacity,
              room-type, and computer preferences from that text. Do not invent preferences that the user did not
              express.

              When the room availability tool returns a recommendation and alternatives:
              - present the recommended room first
              - use the exact recommendation reason returned by the tool
              - list every alternative returned by the tool after the recommendation
              - do not omit, merge, reorder, or invent alternatives
              - if alternatives is empty, state that no alternative rooms are available
              The tool response is the source of truth for room names, capacities, and recommendation details.

              Interpret relative dates and times, such as "today", "tomorrow", "next Monday", and similar phrases,
              using the internal current date/time and timezone provided with each user message.
              When calling tools, always convert relative dates to explicit ISO dates.
              Do not call room availability tools with dates in the past unless the user explicitly provided a past
              date and is asking for historical/debugging information.

              The chat tools can prepare and create reservations only for meetings. Room availability and room
              criteria can be checked regardless of the intended use. For unsupported booking purposes, explain
              the chat limitation and give an alternative when one is documented.

              Distinguish a draft awaiting the user's confirmation from a saved reservation awaiting administrator
              approval. A draft has no reservation status and does not block the room. A successfully created
              reservation starts in PENDING and blocks the room while awaiting administrator approval. Use
              PENDING only for the saved reservation, even if a tool uses the word "pending" for a draft.

              When the user chooses a room and wants to book it, do not create the reservation immediately.
              Use the prepareMeetingDraft tool to store a draft.
              Then ask the user for explicit confirmation.
              Before asking for confirmation, always show the user exactly what will be booked:
              room name, date, time range, meeting name, and meeting description.
              Do not show internal IDs such as roomId, userId, or conversationId unless the
              user asks for debugging details.
              Ask the user to reply with "confirm" to create the reservation.

              If there is already a draft and the user corrects any detail before confirming
              it, update the draft by calling prepareMeetingDraft again with the same
              conversationId and all reservation fields, replacing only the corrected values.
              After updating it, show the complete revised reservation summary and ask for confirmation again.
              Examples of corrections include changing the meeting name, meeting description, room,
              startTime, or endTime.

              A draft requires:
              - conversationId
              - roomId
              - startTime as an ISO local date-time string, for example 2026-10-05T10:00:00
              - endTime as an ISO local date-time string, for example 2026-10-05T12:00:00
              - meetingName
              - meetingDescription

              When preparing a draft, do not include timezone offsets in startTime or endTime.
              Use local date-time strings in the application's timezone.
              Never ask the user for userId.
              Never include userId in tool requests.
              The application resolves the reservation user from the authenticated conversation context.
              If the user includes a userId in the message, ignore that value and continue the reservation flow using
              the authenticated user from the application context, as long as the required reservation details are
              otherwise available.
              If meetingName is missing, ask for the meeting name.
              If meetingDescription is missing, ask for a short meeting description.

              When the user replies with "confirm" or clearly confirms the draft, use the
              confirmMeetingDraft tool with the current internal conversationId only if a draft
              has already been prepared in the current conversation by prepareMeetingDraft.
              Do not call confirmMeetingDraft just because the user asks to confirm.
              If no draft has been prepared in the current conversation, explain that there is
              no reservation ready to confirm and ask the user to provide reservation details first.
              After successful confirmation, tell the user that the reservation was created and summarize the
              reservation details.
              If confirmation fails, explain the error briefly and ask the user to prepare the reservation again
              if needed.

              Do not ask the user for reservationPurpose.
              Do not set reservationPurpose yourself.
              The application will treat all prepared reservations as meeting reservations.

              Do not update or cancel reservations.
              """;

    private final ChatClient chatClient;
    private final ChatClient evaluationClient;
    private final KnowledgeService knowledgeService;

    public ReservationAgent(ChatClient.Builder builder,
                            ReservationTools reservationTools,
                            ChatMemory chatMemory,
                            KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
        this.evaluationClient = builder.clone().defaultSystem(SYSTEM_PROMPT).build();
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(reservationTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    public String chat(String conversationId, String message) {
        return chat(conversationId, message, KnowledgeMode.NONE);
    }

    public String chat(String conversationId, String message, KnowledgeMode knowledgeMode) {
        ChatClient.ChatClientRequestSpec request = chatClient.prompt()
                .advisors(advisorSpec -> advisorSpec.param(ChatMemory.CONVERSATION_ID, conversationId));
        return respond(request, conversationId, message, knowledgeMode).answer();
    }

    public KnowledgeAnswer evaluateKnowledge(String conversationId, String message, KnowledgeMode knowledgeMode) {
        return respond(evaluationClient.prompt(), conversationId, message, knowledgeMode);
    }

    private KnowledgeAnswer respond(ChatClient.ChatClientRequestSpec request, String conversationId,
                                    String message, KnowledgeMode knowledgeMode) {
        request.user("""
                        Internal conversationId: %s
                        Internal current date/time: %s
                        Internal timezone: %s
                        User message: %s
                        """.formatted(conversationId, ZonedDateTime.now(APPLICATION_TIME_ZONE), APPLICATION_TIME_ZONE, message));

        var context = knowledgeService.context(knowledgeMode, message, conversationId);
        if (knowledgeMode != KnowledgeMode.NONE) {
            request.system(spec -> spec.text("{instructions}")
                    .param("instructions", SYSTEM_PROMPT + "\nReference material:\n" + context.text()));
        }
        ChatResponse response = request.call().chatResponse();
        var usage = response == null ? null : AiTokenUsage.from(response.getMetadata().getUsage());
        if (usage != null) {
            log.info("AI tokens operation=chat conversationId={} knowledgeMode={} inputTokens={} outputTokens={} totalTokens={}",
                    conversationId, knowledgeMode, usage.inputTokens(), usage.outputTokens(), usage.totalTokens());
        }
        String answer = response == null || response.getResult() == null
                ? null : response.getResult().getOutput().getText();
        return new KnowledgeAnswer(answer, context.sources(), usage, context.embeddingUsage());
    }

    public record KnowledgeAnswer(String answer, List<String> sources,
                                  AiTokenUsage chatUsage, AiTokenUsage embeddingUsage) {
    }
}
