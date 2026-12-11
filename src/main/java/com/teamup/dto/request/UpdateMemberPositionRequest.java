package com.teamup.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateMemberPositionRequest {

    @Size(max = 100)
    private String position;
}
