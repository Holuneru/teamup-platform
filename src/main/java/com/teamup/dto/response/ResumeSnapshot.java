package com.teamup.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.teamup.enums.ParticipationFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResumeSnapshot {

    private String desiredRole;

    private String summary;

    private ParticipationFormat participationFormat;

    private String availability;

    private String githubUrl;

    private String portfolioUrl;

    private List<SkillSnapshot> skills;

    private List<ExperienceSnapshot> experiences;

    private List<ProjectSnapshot> projects;

    private List<EducationSnapshot> education;

    private LocalDateTime capturedAt;

    public static ResumeSnapshot from(ResumeResponse response) {

        return ResumeSnapshot.builder()
                .desiredRole(response.getDesiredRole())
                .summary(response.getSummary())
                .participationFormat(response.getParticipationFormat())
                .availability(response.getAvailability())
                .githubUrl(response.getGithubUrl())
                .portfolioUrl(response.getPortfolioUrl())
                .skills(
                        response.getSkills() == null
                                ? List.of()
                                : response.getSkills().stream()
                                .map(skill -> SkillSnapshot.builder()
                                        .name(skill.getName())
                                        .build())
                                .toList()
                )
                .experiences(
                        response.getExperiences() == null
                                ? List.of()
                                : response.getExperiences().stream()
                                .map(experience -> ExperienceSnapshot.builder()
                                        .organization(experience.getOrganization())
                                        .position(experience.getPosition())
                                        .startPeriod(experience.getStartPeriod())
                                        .endPeriod(experience.getEndPeriod())
                                        .description(experience.getDescription())
                                        .build())
                                .toList()
                )
                .projects(
                        response.getProjects() == null
                                ? List.of()
                                : response.getProjects().stream()
                                .map(project -> ProjectSnapshot.builder()
                                        .title(project.getTitle())
                                        .link(project.getLink())
                                        .role(project.getRole())
                                        .description(project.getDescription())
                                        .build())
                                .toList()
                )
                .education(
                        response.getEducation() == null
                                ? List.of()
                                : response.getEducation().stream()
                                .map(education -> EducationSnapshot.builder()
                                        .institution(education.getInstitution())
                                        .program(education.getProgram())
                                        .startPeriod(education.getStartPeriod())
                                        .endPeriod(education.getEndPeriod())
                                        .description(education.getDescription())
                                        .build())
                                .toList()
                )
                .capturedAt(LocalDateTime.now())
                .build();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SkillSnapshot {

        private String name;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExperienceSnapshot {

        private String organization;

        private String position;

        private String startPeriod;

        private String endPeriod;

        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProjectSnapshot {

        private String title;

        private String link;

        private String role;

        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EducationSnapshot {

        private String institution;

        private String program;

        private String startPeriod;

        private String endPeriod;

        private String description;
    }
}
