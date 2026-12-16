package com.furniflow.dto;

import jakarta.validation.constraints.*;
import com.furniflow.entity.Role;

public record StaffUpdateRequest(
    @NotBlank @Size(max=120) String name,
    @Size(max=40) String phone,
    @NotBlank @Email @Size(max=180) String email,
    @NotNull Role role
) {}
