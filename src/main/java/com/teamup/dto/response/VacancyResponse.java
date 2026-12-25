package com.teamup.dto.response;

import com.teamup.enums.ParticipationFormat;
import com.teamup.enums.VacancyStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class VacancyResponse {

    private Long id;

    private Long projectId;

    private String projectTitle;

    private Long createdById;

    private String title;

    private String description;

    private ParticipationFormat participationFormat;

    private VacancyStatus status;

    private List<SkillResponse> skills;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime closedAt;
}
