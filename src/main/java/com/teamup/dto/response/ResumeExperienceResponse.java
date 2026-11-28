package com.teamup.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResumeExperienceResponse {

    private Long id;

    private String organization;

    private String position;

    private String startPeriod;

    private String endPeriod;

    private String description;
}
