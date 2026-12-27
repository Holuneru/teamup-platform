package com.teamup.repository;

import com.teamup.entity.ProjectApplication;
import com.teamup.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectApplicationRepository extends JpaRepository<ProjectApplication, Long> {

    List<ProjectApplication> findByProjectId(Long projectId);

    List<ProjectApplication> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<ProjectApplication> findByProjectIdAndUserIdAndStatusIn(
            Long projectId,
            Long userId,
            Collection<ApplicationStatus> statuses
    );

    List<ProjectApplication> findByProjectIdAndStatusOrderByCreatedAtDesc(
            Long projectId,
            ApplicationStatus status
    );

    List<ProjectApplication> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<ProjectApplication> findByProjectIdAndUserId(Long projectId, Long userId);

    Optional<ProjectApplication> findTopByProjectIdAndUserIdOrderByCreatedAtDesc(Long projectId, Long userId);

    Optional<ProjectApplication> findTopByProjectIdAndUserIdAndVacancyIdIsNullOrderByCreatedAtDesc(
            Long projectId,
            Long userId
    );

    boolean existsByVacancyIdAndUserIdAndStatus(
            Long vacancyId,
            Long userId,
            ApplicationStatus status
    );

    List<ProjectApplication> findByProjectIdAndStatus(
            Long projectId,
            ApplicationStatus status
    );

    List<ProjectApplication> findAllByProjectIdAndStatus(
            Long projectId,
            ApplicationStatus status
    );

    void deleteByProjectIdAndUserId(Long projectId, Long userId);

    void deleteByProjectId(Long projectId);
}
