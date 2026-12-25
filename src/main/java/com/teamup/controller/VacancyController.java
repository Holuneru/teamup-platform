package com.teamup.controller;

import com.teamup.dto.request.CreateVacancyRequest;
import com.teamup.dto.response.VacancyResponse;
import com.teamup.enums.ParticipationFormat;
import com.teamup.service.VacancyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class VacancyController {

    private final VacancyService vacancyService;

    @GetMapping("/vacancies")
    public List<VacancyResponse> getCatalog(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) ParticipationFormat format
    ) {
        return vacancyService.getCatalog(search, skill, format);
    }

    @GetMapping("/vacancies/{id}")
    public VacancyResponse getById(@PathVariable Long id) {
        return vacancyService.getById(id);
    }

    @GetMapping("/projects/{projectId}/vacancies")
    public List<VacancyResponse> getByProject(@PathVariable Long projectId) {
        return vacancyService.getByProject(projectId);
    }

    @PostMapping("/projects/{projectId}/vacancies")
    @ResponseStatus(HttpStatus.CREATED)
    public VacancyResponse create(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateVacancyRequest request
    ) {
        return vacancyService.create(projectId, request);
    }

    @PutMapping("/vacancies/{id}")
    public VacancyResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CreateVacancyRequest request
    ) {
        return vacancyService.update(id, request);
    }

    @PostMapping("/vacancies/{id}/close")
    public VacancyResponse close(@PathVariable Long id) {
        return vacancyService.close(id);
    }

    @PostMapping("/vacancies/{id}/reopen")
    public VacancyResponse reopen(@PathVariable Long id) {
        return vacancyService.reopen(id);
    }

    @DeleteMapping("/vacancies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        vacancyService.delete(id);
    }
}
