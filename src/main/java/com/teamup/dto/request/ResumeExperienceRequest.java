package com.teamup.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResumeExperienceRequest {

    private static final String PERIOD_MESSAGE = "Период должен быть в формате ГГГГ-ММ";
    private static final String PERIOD_REGEX = "^\\d{4}-(0[1-9]|1[0-2])$";

    @NotBlank
    @Size(max = 140)
    private String organization;

    @NotBlank
    @Size(max = 140)
    private String position;

    @NotBlank
    @Pattern(regexp = PERIOD_REGEX, message = PERIOD_MESSAGE)
    private String startPeriod;

    @Pattern(regexp = PERIOD_REGEX, message = PERIOD_MESSAGE)
    private String endPeriod;

    @Size(max = 1000)
    private String description;
}
