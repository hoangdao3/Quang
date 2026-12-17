package com.service.sys_srv.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateOwnProfileRequest(
        @NotBlank @Size(max = 120) String fullName,
        @Pattern(regexp = "(?:\\+?[0-9]{8,15})?") String phoneNumber
) {}
