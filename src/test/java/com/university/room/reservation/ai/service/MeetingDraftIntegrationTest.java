package com.university.room.reservation.ai.service;

import com.university.room.reservation.MySqlTestConfiguration;
import com.university.room.reservation.ai.context.AiConversationContext;
import com.university.room.reservation.ai.dto.MeetingDraft;
import com.university.room.reservation.ai.dto.PendingMeetingReservation;
import com.university.room.reservation.ai.tool.ReservationTools;
import com.university.room.reservation.repository.AiConversationRepository;
import com.university.room.reservation.repository.UserRepository;
import com.university.room.reservation.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.ai.openai.api-key=test")
@Import(MySqlTestConfiguration.class)
class MeetingDraftIntegrationTest {

    @Autowired private WebApplicationContext applicationContext;
    @Autowired private FilterChainProxy security;
    @Autowired private ReservationTools reservationTools;
    @Autowired private UserRepository users;
    @Autowired private AiConversationRepository conversations;
    @Autowired private AiConversationContext conversationContext;
    @Autowired private JwtService jwtService;

    @Test
    void onlyOwnerCanConfirmCurrentDraftAndRetryReturnsOriginalReservation() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(applicationContext).addFilters(security).build();
        String conversationId = UUID.randomUUID().toString();
        LocalDate day = LocalDate.now(ZoneId.of("Europe/Belgrade")).plusDays(3);
        MeetingDraft oldDraft = prepare(conversationId, "Pera", day, "Original");
        MeetingDraft draft = prepare(conversationId, "Pera", day, "Corrected");
        String url = "/api/ai/drafts/" + draft.draftId();

        mvc.perform(get(url).header("Authorization", token("Pera")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.meetingName").value("Corrected"));
        mvc.perform(post(url + "/confirm")).andExpect(status().isForbidden());
        mvc.perform(post(url + "/confirm").header("Authorization", token("Mika")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/ai/drafts/" + oldDraft.draftId() + "/confirm").header("Authorization", token("Pera")))
                .andExpect(status().isConflict());

        String confirmed = mvc.perform(post(url + "/confirm").header("Authorization", token("Pera")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.meetingName").value("Corrected"))
                .andExpect(jsonPath("$.reservationStatus").value("Pending"))
                .andReturn().getResponse().getContentAsString();
        String repeated = mvc.perform(post(url + "/confirm").header("Authorization", token("Pera")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(repeated).isEqualTo(confirmed);

        MeetingDraft conflict = prepare(UUID.randomUUID().toString(), "Mika", day, "Same slot");
        mvc.perform(post("/api/ai/drafts/" + conflict.draftId() + "/confirm").header("Authorization", token("Mika")))
                .andExpect(status().isConflict());
    }

    private MeetingDraft prepare(String conversationId, String username, LocalDate day, String name) {
        Long userId = users.findByUsername(username).orElseThrow().getId();
        conversations.createIfAbsent(conversationId, userId);
        conversationContext.set(conversationId, userId);
        try {
            PendingMeetingReservation input = new PendingMeetingReservation();
            input.setRoomId(4L);
            input.setStartTime(day.atTime(10, 0).toString());
            input.setEndTime(day.atTime(11, 0).toString());
            input.setMeetingName(name);
            input.setMeetingDescription("Integration test");
            return reservationTools.prepareMeetingDraft(input);
        } finally {
            conversationContext.clear();
        }
    }

    private String token(String username) {
        return "Bearer " + jwtService.generateToken(username);
    }
}
