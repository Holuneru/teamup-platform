package com.teamup.mapper;

import com.teamup.dto.response.ResumeEducationResponse;
import com.teamup.dto.response.ResumeExperienceResponse;
import com.teamup.dto.response.ResumeProjectResponse;
import com.teamup.dto.response.ResumeResponse;
import com.teamup.entity.Resume;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
@RequiredArgsConstructor
public class ResumeMapper {

    private final SkillMapper skillMapper;

    public ResumeResponse toResponse(Resume resume) {

        return ResumeResponse.builder()
                .id(resume.getId())
                .desiredRole(resume.getDesiredRole())
                .summary(resume.getSummary())
                .status(resume.getStatus())
                .participationFormat(resume.getParticipationFormat())
                .availability(resume.getAvailability())
                .githubUrl(resume.getGithubUrl())
                .portfolioUrl(resume.getPortfolioUrl())
                .skills(
                        resume.getSkills()
                                .stream()
                                .sorted(Comparator.comparing(skill -> skill.getName().toLowerCase()))
                                .map(skillMapper::toResponse)
                                .toList()
                )
                .experiences(
                        resume.getExperiences()
                                .stream()
                                .map(experience -> ResumeExperienceResponse.builder()
                                        .id(experience.getId())
                                        .organization(experience.getOrganization())
                                        .position(experience.getPosition())
                                        .startPeriod(experience.getStartPeriod())
                                        .endPeriod(experience.getEndPeriod())
                                        .description(experience.getDescription())
                                        .build())
                                .toList()
                )
                .projects(
                        resume.getProjects()
                                .stream()
                                .map(project -> ResumeProjectResponse.builder()
                                        .id(project.getId())
                                        .title(project.getTitle())
                                        .link(project.getLink())
                                        .role(project.getRole())
                                        .description(project.getDescription())
                                        .build())
                                .toList()
                )
                .education(
                        resume.getEducation()
                                .stream()
                                .map(education -> ResumeEducationResponse.builder()
                                        .id(education.getId())
                                        .institution(education.getInstitution())
                                        .program(education.getProgram())
                                        .startPeriod(education.getStartPeriod())
                                        .endPeriod(education.getEndPeriod())
                                        .description(education.getDescription())
                                        .build())
                                .toList()
                )
                .updatedAt(resume.getUpdatedAt())
                .build();
    }
}
