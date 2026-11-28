package com.teamup.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResumeProjectRequest {

    @NotBlank
    @Size(max = 140)
    private String title;

    @Size(max = 300)
    private String link;

    @Size(max = 140)
    private String role;

    @Size(max = 1000)
    private String description;
}
