package com.teamup.repository;

import com.teamup.entity.ProjectVacancy;
import com.teamup.enums.VacancyStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectVacancyRepository extends JpaRepository<ProjectVacancy, Long> {

    @EntityGraph(attributePaths = "skills")
    List<ProjectVacancy> findByStatusOrderByCreatedAtDesc(VacancyStatus status);

    @EntityGraph(attributePaths = "skills")
    List<ProjectVacancy> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    @EntityGraph(attributePaths = "skills")
    List<ProjectVacancy> findByProjectIdAndStatusOrderByCreatedAtDesc(
            Long projectId,
            VacancyStatus status
    );

    void deleteByProjectId(Long projectId);
}
