package com.teamup.controller;

import com.teamup.dto.request.ResumeRequest;
import com.teamup.dto.response.ResumeResponse;
import com.teamup.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resume")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class ResumeController {

    private final ResumeService resumeService;

    @GetMapping("/me")
    public ResumeResponse getMine() {
        return resumeService.getMine();
    }

    @PutMapping("/me")
    public ResumeResponse save(@Valid @RequestBody ResumeRequest request) {
        return resumeService.save(request);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMine() {
        resumeService.deleteMine();
    }

    @PostMapping("/me/publish")
    public ResumeResponse publish() {
        return resumeService.publish();
    }

    @PostMapping("/me/unpublish")
    public ResumeResponse unpublish() {
        return resumeService.unpublish();
    }
}
