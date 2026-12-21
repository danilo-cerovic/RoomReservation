package com.university.room.reservation.ai.dto;

import java.time.LocalDateTime;

public record MeetingDraft(String draftId, Long roomId, String roomName, LocalDateTime startTime,
                           LocalDateTime endTime, String meetingName, String meetingDescription) {
}
