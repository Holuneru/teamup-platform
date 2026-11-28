package com.teamup.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResumeProjectResponse {

    private Long id;

    private String title;

    private String link;

    private String role;

    private String description;
}
