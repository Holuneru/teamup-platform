package com.teamup.dto.request;

import com.teamup.enums.ParticipationFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
public class CreateVacancyRequest {

    @NotBlank(message = "Укажите название вакансии")
    @Size(max = 140, message = "Название вакансии не должно превышать 140 символов")
    private String title;

    @Size(max = 2000, message = "Описание вакансии не должно превышать 2000 символов")
    private String description;

    private ParticipationFormat participationFormat;

    private Set<Long> skillIds = new LinkedHashSet<>();
}
