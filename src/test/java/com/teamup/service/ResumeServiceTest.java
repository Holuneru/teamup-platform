package com.teamup.service;

import com.teamup.dto.request.ResumeExperienceRequest;
import com.teamup.dto.request.ResumeRequest;
import com.teamup.dto.response.ResumeResponse;
import com.teamup.entity.Resume;
import com.teamup.entity.Skill;
import com.teamup.enums.ResumeStatus;
import com.teamup.exception.ResourceNotFoundException;
import com.teamup.exception.SkillNotFoundException;
import com.teamup.mapper.ResumeMapper;
import com.teamup.mapper.SkillMapper;
import com.teamup.repository.ResumeRepository;
import com.teamup.repository.SkillRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResumeServiceTest {

    private static final Long USER_ID = 7L;

    private ResumeRepository resumeRepository;
    private SkillRepository skillRepository;
    private ResumeService service;

    @BeforeEach
    void setUp() {
        resumeRepository = mock(ResumeRepository.class);
        skillRepository = mock(SkillRepository.class);
        service = new ResumeService(
                resumeRepository,
                skillRepository,
                new ResumeMapper(new SkillMapper())
        );
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(USER_ID, "test", List.of())
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getMineThrowsWhenResumeIsMissing() {
        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getMine());
    }

    @Test
    void saveCreatesResumeForCurrentUser() {

        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(resumeRepository.save(any(Resume.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(skillRepository.findAllById(any()))
                .thenReturn(List.of(Skill.builder().id(1L).name("Java").build()));

        ResumeExperienceRequest experience = new ResumeExperienceRequest();
        experience.setOrganization("Яндекс");
        experience.setPosition("Стажёр");
        experience.setStartPeriod("2024-06");
        experience.setDescription("  Разработка сервиса  ");

        ResumeRequest request = new ResumeRequest();
        request.setDesiredRole("  Backend-разработчик  ");
        request.setSummary("  Пишу на Java  ");
        request.setSkillIds(List.of(1L));
        request.setExperiences(List.of(experience));

        ResumeResponse response = service.save(request);

        assertEquals("Backend-разработчик", response.getDesiredRole());
        assertEquals("Пишу на Java", response.getSummary());
        assertEquals(ResumeStatus.DRAFT, response.getStatus());
        assertEquals(1, response.getSkills().size());
        assertEquals("Java", response.getSkills().get(0).getName());
        assertEquals(1, response.getExperiences().size());
        assertEquals("Разработка сервиса", response.getExperiences().get(0).getDescription());

        ArgumentCaptor<Resume> captor = ArgumentCaptor.forClass(Resume.class);
        verify(resumeRepository).save(captor.capture());
        assertEquals(USER_ID, captor.getValue().getUserId());
        assertEquals(0, captor.getValue().getExperiences().get(0).getSortOrder());
    }

    @Test
    void saveUpdatesExistingResumeAndPreservesStatus() {

        Resume existing = Resume.builder()
                .id(10L)
                .userId(USER_ID)
                .status(ResumeStatus.PUBLISHED)
                .desiredRole("Старая роль")
                .summary("Старое описание")
                .build();

        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));
        when(resumeRepository.save(any(Resume.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(skillRepository.findAllById(any())).thenReturn(List.of());

        ResumeRequest request = new ResumeRequest();
        request.setDesiredRole("Frontend-разработчик");
        request.setSummary("");
        request.setSkillIds(List.of());

        ResumeResponse response = service.save(request);

        assertEquals("Frontend-разработчик", response.getDesiredRole());
        assertNull(response.getSummary());
        assertEquals(ResumeStatus.PUBLISHED, response.getStatus());
        assertTrue(existing.getExperiences().isEmpty());
    }

    @Test
    void saveClearsUnspecifiedOptionalFields() {

        Resume existing = Resume.builder()
                .id(10L)
                .userId(USER_ID)
                .status(ResumeStatus.DRAFT)
                .desiredRole("Backend")
                .summary("Описание")
                .availability("20 часов в неделю")
                .build();

        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));
        when(resumeRepository.save(any(Resume.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(skillRepository.findAllById(any())).thenReturn(List.of());

        service.save(new ResumeRequest());

        assertNull(existing.getDesiredRole());
        assertNull(existing.getSummary());
        assertNull(existing.getAvailability());
    }

    @Test
    void saveRejectsUnknownSkill() {
        when(skillRepository.findAllById(any())).thenReturn(List.of());

        ResumeRequest request = new ResumeRequest();
        request.setSkillIds(List.of(5L));

        assertThrows(SkillNotFoundException.class, () -> service.save(request));
        verify(resumeRepository, never()).save(any(Resume.class));
    }

    @Test
    void publishRequiresDesiredRoleAndSummary() {

        Resume existing = Resume.builder()
                .id(10L)
                .userId(USER_ID)
                .status(ResumeStatus.DRAFT)
                .desiredRole("Backend")
                .build();

        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));

        assertThrows(RuntimeException.class, () -> service.publish());
        assertEquals(ResumeStatus.DRAFT, existing.getStatus());
    }

    @Test
    void publishMarksResumeAsPublished() {

        Resume existing = Resume.builder()
                .id(10L)
                .userId(USER_ID)
                .status(ResumeStatus.DRAFT)
                .desiredRole("Backend")
                .summary("Описание")
                .build();

        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));
        when(resumeRepository.save(any(Resume.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResumeResponse response = service.publish();

        assertEquals(ResumeStatus.PUBLISHED, response.getStatus());
    }

    @Test
    void unpublishMarksResumeAsDraft() {

        Resume existing = Resume.builder()
                .id(10L)
                .userId(USER_ID)
                .status(ResumeStatus.PUBLISHED)
                .desiredRole("Backend")
                .summary("Описание")
                .build();

        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));
        when(resumeRepository.save(any(Resume.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResumeResponse response = service.unpublish();

        assertEquals(ResumeStatus.DRAFT, response.getStatus());
    }

    @Test
    void deleteRemovesOwnResume() {

        Resume existing = Resume.builder().id(10L).userId(USER_ID).build();
        when(resumeRepository.findByUserId(USER_ID)).thenReturn(Optional.of(existing));

        service.deleteMine();

        verify(resumeRepository).delete(existing);
    }
}
