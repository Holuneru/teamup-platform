package com.teamup.dto.request;

import com.teamup.enums.ParticipationFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ResumeRequest {

    @Size(max = 140)
    private String desiredRole;

    @Size(max = 2000)
    private String summary;

    private ParticipationFormat participationFormat;

    @Size(max = 140)
    private String availability;

    @Size(max = 300)
    private String githubUrl;

    @Size(max = 300)
    private String portfolioUrl;

    private List<Long> skillIds = new ArrayList<>();

    @Valid
    private List<ResumeExperienceRequest> experiences = new ArrayList<>();

    @Valid
    private List<ResumeProjectRequest> projects = new ArrayList<>();

    @Valid
    private List<ResumeEducationRequest> education = new ArrayList<>();
}
