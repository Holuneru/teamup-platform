package com.teamup.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResumeEducationResponse {

    private Long id;

    private String institution;

    private String program;

    private String startPeriod;

    private String endPeriod;

    private String description;
}
