package com.teamup.dto.response;

import com.teamup.enums.ParticipationFormat;
import com.teamup.enums.ResumeStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class ResumeResponse {

    private Long id;

    private String desiredRole;

    private String summary;

    private ResumeStatus status;

    private ParticipationFormat participationFormat;

    private String availability;

    private String githubUrl;

    private String portfolioUrl;

    private List<SkillResponse> skills;

    private List<ResumeExperienceResponse> experiences;

    private List<ResumeProjectResponse> projects;

    private List<ResumeEducationResponse> education;

    private LocalDateTime updatedAt;
}
