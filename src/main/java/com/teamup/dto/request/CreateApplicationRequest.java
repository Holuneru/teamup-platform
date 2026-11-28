package com.teamup.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateApplicationRequest {

    private Long resumeId;

    @Size(max = 1000)
    private String coverLetter;
}
