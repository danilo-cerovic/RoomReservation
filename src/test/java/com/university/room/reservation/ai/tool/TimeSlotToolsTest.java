package com.university.room.reservation.ai.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.support.ToolCallbacks;

import static org.assertj.core.api.Assertions.assertThat;

class TimeSlotToolsTest {

    @ParameterizedTest
    @CsvSource({
            "14:45, 15:00, 15, true",
            "15:00, 15:15, 15, true",
            "15:00, 15:30, 30, true",
            "10:10, 10:40, 30, false",
            "15:00, 15:00, 0, false",
            "15:00, 14:45, -15, false",
            "15:30, 15:00, -30, false"
    })
    void checksSameDayIntervals(String start, String end, long duration, boolean valid) {
        var result = new TimeSlotTools().validateTimeSlot(start, end);
        assertThat(result.startTime()).isEqualTo(start);
        assertThat(result.endTime()).isEqualTo(end);
        assertThat(result.durationMinutes()).isEqualTo(duration);
        assertThat(result.valid()).isEqualTo(valid);
    }

    @Test
    void halfHourCanMeetMinimumDurationAndFailBothBoundaries() {
        var result = new TimeSlotTools().validateTimeSlot("10:10", "10:40");
        assertThat(result.durationMinutes()).isEqualTo(30);
        assertThat(result.meetsMinimumDuration()).isTrue();
        assertThat(result.startAligned()).isFalse();
        assertThat(result.endAligned()).isFalse();
    }

    @Test
    void springAiReturnsExplicitVerdictToModel() throws Exception {
        var tool = ToolCallbacks.from(new TimeSlotTools())[0];
        assertThat(tool.getToolDefinition().name()).isEqualTo("validateTimeSlot");
        String response = tool.call("""
                {"startTime":"15:00","endTime":"15:30"}
                """);
        var result = new ObjectMapper().readTree(response);
        assertThat(result.required("startTime").asText()).isEqualTo("15:00");
        assertThat(result.required("endTime").asText()).isEqualTo("15:30");
        assertThat(result.required("valid").booleanValue()).isTrue();
        assertThat(result.required("durationMinutes").intValue()).isEqualTo(30);
    }
}
