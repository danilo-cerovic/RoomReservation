package com.university.room.reservation.mcp;

import com.university.room.reservation.dto.RoomDTO;
import com.university.room.reservation.exception.ResourceNotFoundException;
import com.university.room.reservation.service.RoomService;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RoomMcpConfiguration {

    @Bean
    ToolCallbackProvider roomMcpTools(RoomService roomService) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(new RoomDetailsTool(roomService))
                .build();
    }

    static class RoomDetailsTool {

        private final RoomService roomService;

        RoomDetailsTool(RoomService roomService) {
            this.roomService = roomService;
        }

        @Tool(description = "Get a room's name, type, capacity, and number of computers by its ID.")
        public RoomDTO getRoomDetails(@ToolParam(description = "Positive ID of the room.") Long roomId) {
            if (roomId == null || roomId <= 0) {
                throw new IllegalArgumentException("Room ID must be positive");
            }
            try {
                return roomService.getRoomById(roomId);
            } catch (ResourceNotFoundException exception) {
                throw new IllegalArgumentException("Room not found: " + roomId, exception);
            }
        }
    }
}
