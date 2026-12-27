package com.teamup.dto.response;

import com.teamup.enums.ApplicationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ApplicationResponse {

    private Long id;

    private Long projectId;

    private String projectTitle;

    private Long vacancyId;

    private String vacancyTitle;

    private UserShortResponse applicant;

    private ApplicationStatus status;

    private String coverLetter;

    private ResumeSnapshot resume;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
