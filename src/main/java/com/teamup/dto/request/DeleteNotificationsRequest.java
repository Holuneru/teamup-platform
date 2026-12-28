package com.teamup.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class DeleteNotificationsRequest {

    @NotEmpty
    private List<@NotNull Long> ids;
}
