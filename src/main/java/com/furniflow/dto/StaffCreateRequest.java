package com.furniflow.dto;

import com.furniflow.entity.Role;
import jakarta.validation.constraints.*;

public record StaffCreateRequest(
    @NotBlank @Size(max=120) String name,
    @Size(max=40) String phone,
    @NotBlank @Email @Size(max=180) String email,
    @NotBlank @Size(min=10, max=200) String password,
    @NotNull Role role
) {}
