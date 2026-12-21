package com.university.room.reservation.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.room.reservation.ai.dto.MeetingDraft;
import com.university.room.reservation.ai.dto.PendingMeetingReservation;
import com.university.room.reservation.dto.ReservationDTO;
import com.university.room.reservation.model.enums.ReservationPurpose;
import com.university.room.reservation.repository.UserRepository;
import com.university.room.reservation.request.ReservationRequest;
import com.university.room.reservation.service.ReservationService;
import com.university.room.reservation.service.RoomService;
import com.university.room.reservation.util.ReservationValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MeetingDraftService {

    private static final ZoneId APPLICATION_TIME_ZONE = ZoneId.of("Europe/Belgrade");

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;
    private final RoomService roomService;
    private final ReservationService reservationService;

    @Transactional
    public MeetingDraft prepare(String conversationId, Long userId, PendingMeetingReservation input) {
        ReservationRequest request = meetingRequest(userId, input.getRoomId(), parseTime(input.getStartTime()),
                parseTime(input.getEndTime()), input.getMeetingName(), input.getMeetingDescription());
        Long conversationKey = jdbc.queryForList("""
                SELECT id FROM ai_conversation WHERE conversation_id = ? AND user_id = ? FOR UPDATE
                """, Long.class, conversationId, userId).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        var room = roomService.getRoomById(request.getRoomId());
        MeetingDraft draft = new MeetingDraft(UUID.randomUUID().toString(), room.getId(), room.getName(),
                request.getStartTime(), request.getEndTime(), request.getMeetingName(), request.getMeetingDescription());
        jdbc.update("INSERT INTO ai_meeting_draft (draft_id, conversation_id, preview) VALUES (?, ?, ?)",
                draft.draftId(), conversationKey, writeJson(draft));
        return draft;
    }

    public MeetingDraft preview(UUID draftId, String username) {
        return readJson(ownedDraft(draftId, userId(username)).preview(), MeetingDraft.class);
    }

    @Transactional
    public ReservationDTO confirm(UUID draftId, String username) {
        Long userId = userId(username);
        StoredDraft draft = ownedDraft(draftId, userId);
        // Serialize confirmation and replacement for a conversation before reading the current draft.
        jdbc.queryForObject("SELECT id FROM ai_conversation WHERE id = ? FOR UPDATE", Long.class, draft.conversationId());
        draft = jdbc.query("""
                SELECT id, conversation_id, preview, confirmation FROM ai_meeting_draft WHERE id = ? FOR UPDATE
                """, MeetingDraftService::storedDraft, draft.id()).stream().findFirst()
                .orElseThrow(MeetingDraftService::draftNotFound);

        if (draft.confirmation() != null) {
            return readJson(draft.confirmation(), ReservationDTO.class);
        }
        Long latestId = jdbc.queryForObject("""
                SELECT id FROM ai_meeting_draft WHERE conversation_id = ? ORDER BY id DESC LIMIT 1 FOR UPDATE
                """, Long.class, draft.conversationId());
        if (!draft.id().equals(latestId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A newer draft exists. Review it before confirming.");
        }

        MeetingDraft preview = readJson(draft.preview(), MeetingDraft.class);
        ReservationRequest request = meetingRequest(userId, preview.roomId(), preview.startTime(), preview.endTime(),
                preview.meetingName(), preview.meetingDescription());
        if (jdbc.queryForList("SELECT id FROM room WHERE id = ? FOR UPDATE", Long.class, preview.roomId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
        }
        if (!jdbc.queryForList("""
                SELECT id FROM reservation
                WHERE room_id = ? AND reservation_status IN ('PENDING', 'APPROVED')
                  AND start_time < ? AND end_time > ?
                LIMIT 1 FOR UPDATE
                """, Long.class, preview.roomId(), preview.endTime(), preview.startTime()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The room is no longer available for this time");
        }
        ReservationDTO reservation = reservationService.createReservation(request);
        jdbc.update("UPDATE ai_meeting_draft SET confirmation = ? WHERE id = ?", writeJson(reservation), draft.id());
        return reservation;
    }

    private StoredDraft ownedDraft(UUID draftId, Long userId) {
        return jdbc.query("""
                SELECT d.id, d.conversation_id, d.preview, d.confirmation
                FROM ai_meeting_draft d JOIN ai_conversation c ON c.id = d.conversation_id
                WHERE d.draft_id = ? AND c.user_id = ?
                """, MeetingDraftService::storedDraft, draftId.toString(), userId).stream().findFirst()
                .orElseThrow(MeetingDraftService::draftNotFound);
    }

    private static StoredDraft storedDraft(ResultSet row, int rowNumber) throws SQLException {
        return new StoredDraft(row.getLong("id"), row.getLong("conversation_id"),
                row.getString("preview"), row.getString("confirmation"));
    }

    private Long userId(String username) {
        return userRepository.findByUsername(username).map(user -> user.getId())
                .orElseThrow(MeetingDraftService::draftNotFound);
    }

    private static ResponseStatusException draftNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Meeting draft not found");
    }

    private static ReservationRequest meetingRequest(Long userId, Long roomId, LocalDateTime start, LocalDateTime end,
                                                     String name, String description) {
        if (roomId == null || start.isBefore(LocalDateTime.now(APPLICATION_TIME_ZONE))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A room and a future start time are required");
        }
        ReservationRequest request = new ReservationRequest();
        request.setUserId(userId);
        request.setRoomId(roomId);
        request.setStartTime(start);
        request.setEndTime(end);
        request.setReservationPurpose(ReservationPurpose.MEETING.getValue());
        request.setMeetingName(name);
        request.setMeetingDescription(description);
        ReservationValidator.validateReservationDuration(request);
        ReservationValidator.validateMeetingReservation(request);
        return request;
    }

    private static LocalDateTime parseTime(String time) {
        try {
            if (time != null) {
                return LocalDateTime.parse(time);
            }
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use an ISO local date and time", exception);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start and end times are required");
    }

    private <T> T readJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Invalid stored meeting draft data", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not store meeting draft data", exception);
        }
    }

    private record StoredDraft(Long id, Long conversationId, String preview, String confirmation) {
    }
}
