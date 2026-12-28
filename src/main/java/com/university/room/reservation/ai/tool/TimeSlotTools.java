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

    @Tool(description = """
            Check the time boundaries and minimum duration of a single same-day reservation.
            Supply startTime and endTime as local HH:mm strings. No date or room is needed.
            This does not check occupancy or book a room.
            """)
    public ReservationValidator.TimeSlotCheck validateTimeSlot(String startTime, String endTime) {
        try {
            var result = ReservationValidator.checkSameDaySlot(LocalTime.parse(startTime), LocalTime.parse(endTime));
            log.info("validateTimeSlot start={} end={} valid={}", startTime, endTime, result.isValid());
            return result;
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Use valid local times in HH:mm format.");
        }
    }
}
