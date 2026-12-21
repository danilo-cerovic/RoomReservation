package com.university.room.reservation.ai.controller;

import com.university.room.reservation.ai.dto.MeetingDraft;
import com.university.room.reservation.ai.service.MeetingDraftService;
import com.university.room.reservation.dto.ReservationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/ai/drafts")
public class MeetingDraftController {

    private final MeetingDraftService meetingDraftService;

    @GetMapping("/{draftId}")
    public MeetingDraft preview(@PathVariable UUID draftId, Authentication authentication) {
        return meetingDraftService.preview(draftId, authentication.getName());
    }

    @PostMapping("/{draftId}/confirm")
    public ReservationDTO confirm(@PathVariable UUID draftId, Authentication authentication) {
        return meetingDraftService.confirm(draftId, authentication.getName());
    }
}
