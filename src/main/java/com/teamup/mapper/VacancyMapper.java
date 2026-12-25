package com.teamup.mapper;

import com.teamup.dto.response.SkillResponse;
import com.teamup.dto.response.VacancyResponse;
import com.teamup.entity.ProjectVacancy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
public class VacancyMapper {

    private final SkillMapper skillMapper;

    public VacancyResponse toResponse(ProjectVacancy vacancy, String projectTitle) {

        return VacancyResponse.builder()
                .id(vacancy.getId())
                .projectId(vacancy.getProjectId())
                .projectTitle(projectTitle)
                .createdById(vacancy.getCreatedById())
                .title(vacancy.getTitle())
                .description(vacancy.getDescription())
                .participationFormat(vacancy.getParticipationFormat())
                .status(vacancy.getStatus())
                .skills(
                        vacancy.getSkills() == null
                                ? List.of()
                                : vacancy.getSkills()
                                .stream()
                                .sorted(Comparator.comparing(
                                        skill -> skill.getName() == null ? "" : skill.getName().toLowerCase()
                                ))
                                .map(skillMapper::toResponse)
                                .toList()
                )
                .createdAt(vacancy.getCreatedAt())
                .updatedAt(vacancy.getUpdatedAt())
                .closedAt(vacancy.getClosedAt())
                .build();
    }
}
