package com.university.room.reservation.ai.tool;

import com.university.room.reservation.util.ReservationValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;

@Component
@Slf4j
public class TimeSlotTools {

    public record TimeSlotResult(String startTime, String endTime, long durationMinutes,
                                 boolean startAligned, boolean endAligned,
                                 boolean meetsMinimumDuration, boolean valid) {}

    @Tool(description = """
            Check the time boundaries and minimum duration of a single same-day reservation.
            Supply startTime and endTime as local HH:mm strings. No date or room is needed.
            Preserve the user's start and end even when the end precedes the start.
            The result echoes the times supplied to this tool.
            This does not check occupancy or book a room.
            """)
    public TimeSlotResult validateTimeSlot(String startTime, String endTime) {
        try {
            var result = ReservationValidator.checkSameDaySlot(LocalTime.parse(startTime), LocalTime.parse(endTime));
            log.info("validateTimeSlot start={} end={} valid={}", startTime, endTime, result.isValid());
            return new TimeSlotResult(startTime, endTime, result.durationMinutes(),
                    result.startAligned(), result.endAligned(), result.meetsMinimumDuration(), result.isValid());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Use valid local times in HH:mm format.");
        }
    }
}
