package com.university.room.reservation.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.room.reservation.MySqlTestConfiguration;
import com.university.room.reservation.dto.RoomDTO;
import com.university.room.reservation.security.JwtService;
import com.university.room.reservation.service.RoomService;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.ai.openai.api-key=test", "server.shutdown=immediate"})
@Import(MySqlTestConfiguration.class)
class RoomMcpIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private RoomService roomService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void externalClientCanDiscoverAndCallOnlyTheRoomDetailsTool() throws Exception {
        String baseUrl = "http://127.0.0.1:" + port;
        HttpRequest unauthenticated = HttpRequest.newBuilder(URI.create(baseUrl + "/mcp/sse"))
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "text/event-stream")
                .build();
        var denied = HttpClient.newHttpClient().send(unauthenticated, HttpResponse.BodyHandlers.discarding());
        assertThat(denied.statusCode()).isIn(401, 403);

        var transport = HttpClientSseClientTransport.builder(baseUrl)
                .sseEndpoint("/mcp/sse")
                .requestBuilder(HttpRequest.newBuilder()
                        .header("Authorization", "Bearer " + jwtService.generateToken("Pera")))
                .build();

        RoomDTO expectedRoom = roomService.getRoomById(4L);
        try (var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(5)).build()) {
            client.initialize();
            assertThat(client.listTools().tools()).extracting(McpSchema.Tool::name)
                    .containsExactly("getRoomDetails");

            var result = client.callTool(new McpSchema.CallToolRequest("getRoomDetails", Map.of("roomId", 4L)));
            assertThat(result.isError()).isNotEqualTo(true);
            assertThat(result.content()).singleElement().isInstanceOf(McpSchema.TextContent.class);
            var room = objectMapper.readTree(((McpSchema.TextContent) result.content().get(0)).text());
            assertThat(room.path("id").asLong()).isEqualTo(expectedRoom.getId());
            assertThat(room.path("name").asText()).isEqualTo(expectedRoom.getName());
            assertThat(room.path("roomType").asText()).isEqualTo(expectedRoom.getRoomType());
            assertThat(room.path("capacity").asInt()).isEqualTo(expectedRoom.getCapacity());
            assertThat(room.path("numberOfComputers").asInt()).isEqualTo(expectedRoom.getNumberOfComputers());

            var missing = client.callTool(new McpSchema.CallToolRequest("getRoomDetails", Map.of("roomId", 999999L)));
            assertThat(missing.isError()).isTrue();
            assertThat(missing.content()).anySatisfy(content -> {
                assertThat(content).isInstanceOfSatisfying(McpSchema.TextContent.class,
                        text -> assertThat(text.text()).contains("Room not found: 999999"));
            });
        }
    }
}
