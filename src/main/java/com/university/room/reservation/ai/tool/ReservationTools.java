package com.university.room.reservation.ai.tool;

import com.university.room.reservation.ai.dto.MeetingDraft;
import com.university.room.reservation.ai.dto.PendingMeetingReservation;
import com.university.room.reservation.ai.dto.RoomRecommendationResponse;
import com.university.room.reservation.ai.dto.RoomRecommendationDecision;
import com.university.room.reservation.ai.dto.RoomSearchToolResponse;
import com.university.room.reservation.ai.context.AiConversationContext;
import com.university.room.reservation.ai.request.RoomSearchRequest;
import com.university.room.reservation.ai.service.AiToolCallLogService;
import com.university.room.reservation.ai.service.MeetingDraftService;
import com.university.room.reservation.ai.service.RoomRecommendationCoordinator;
import com.university.room.reservation.dto.RoomDTO;
import com.university.room.reservation.exception.ValidationException;
import com.university.room.reservation.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ReservationTools {

    private final RoomService roomService;
    private final MessageSource messageSource;
    private final MeetingDraftService meetingDraftService;
    private final RoomRecommendationCoordinator roomRecommendationCoordinator;
    private final AiToolCallLogService aiToolCallLogService;
    private final AiConversationContext aiConversationContext;

    @Tool(description = """
            Finds available meeting rooms for a given date, time range, capacity, and capacity preference.                                                                                                                                                                                                                   \s
                                                                                                                                                                                                                                                                                                                              \s
            Use this tool only when the user provided:                                                                                                                                                                                                                                                                       \s
             - date                                                                                                                                                                                                                                                                                                           \s
             - start time                                                                                                                                                                                                                                                                                                     \s
             - end time                                                                                                                                                                                                                                                                                                       \s
             - capacity                                                                                                                                                                                                                                                                                                       \s
                                                                                                                                                                                                                                                                                                                              \s
            Set recommendationQuery to the user's exact room-search request.                                                                                                                                                                                                                                                 \s
            The application uses that query to interpret capacity, room-type, and computer preferences.                                                                                                                                                                                                                      \s
                                                                                                                                                                                                                                                                                                                              \s
            Do not mention capacityPreference to the user unless they ask for debugging details.                                                                                                                                                                                                                             \s
                                                                                                                                                                                                                                                                                                                              \s
            When available rooms are returned with a recommendation, present the recommended room first.                                                                                                                                                                                                                     \s
            Use the recommendation reason from the tool response.                                                                                                                                                                                                                                                            \s
            Then list the other available rooms as alternatives.                                                                                                                                                                                                                                                             \s
            Do not invent recommendation reasons.
            """)
    public RoomSearchToolResponse findAvailableRooms(RoomSearchRequest request) {
        String conversationId = resolveConversationId();
        request.setConversationId(conversationId);
        Long userId = resolveUserId();

        try {
            List<RoomDTO> rooms = roomService.findAvailableRooms(
                    request.getDate(),
                    request.getStartTime(),
                    request.getEndTime(),
                    request.getCapacity()
            );

            RoomRecommendationDecision decision = roomRecommendationCoordinator.recommend(
                    rooms,
                    request,
                    userId
            );
            RoomRecommendationResponse recommendation = decision.response();

            RoomSearchToolResponse response = RoomSearchToolResponse.builder()
                    .success(true)
                    .rooms(rooms)
                    .recommendation(recommendation)
                    .build();

            logToolCall(conversationId, userId, "findAvailableRooms", request, response, true, null);

            return response;
        }  catch (ValidationException e) {
            String message = getMessage(e.getMessageKey(), e.getParams());

            RoomSearchToolResponse response = RoomSearchToolResponse.builder()
                    .success(false)
                    .rooms(List.of())
                    .errorMessage(message)
                    .build();

            logToolCall(conversationId, userId, "findAvailableRooms", request, response, false, message);

            return response;
        } catch (RuntimeException e) {
            logToolCall(conversationId, userId, "findAvailableRooms", request, null, false, e.getMessage());
            throw e;
        }
    }

    @Tool(description = """
          Prepares a meeting reservation draft after the user selected a room.
          Use it again when details change. Each draft has its own ID and must be reviewed
          and confirmed through the application API before a reservation is created.
          """)
    public MeetingDraft prepareMeetingDraft(PendingMeetingReservation draft) {
        String conversationId = resolveConversationId();
        draft.setConversationId(conversationId);
        Long userId = resolveUserId();
        MeetingDraft prepared = meetingDraftService.prepare(conversationId, userId, draft);
        aiConversationContext.setPreparedDraftId(prepared.draftId());
        logToolCall(conversationId, userId, "prepareMeetingDraft", draft, prepared, true, null);
        return prepared;
    }

    private String getMessage(String messageKey, Object... params) {
        return messageSource.getMessage(
                messageKey,
                params,
                LocaleContextHolder.getLocale()
        );
    }

    private String resolveConversationId() {
        return aiConversationContext.getConversationId().orElseThrow();
    }

    private Long resolveUserId() {
        return aiConversationContext.getUserId()
                .orElse(null);
    }

    private void logToolCall(String conversationId,
                             Long userId,
                             String toolName,
                             Object input,
                             Object output,
                             boolean success,
                             String errorMessage) {
        aiToolCallLogService.logToolCall(conversationId, userId, toolName, input, output, success, errorMessage);
    }

}
