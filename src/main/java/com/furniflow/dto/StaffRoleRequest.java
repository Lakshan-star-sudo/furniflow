package com.furniflow.dto;

import com.furniflow.entity.Role;
import jakarta.validation.constraints.NotNull;

public record StaffRoleRequest(@NotNull Role role) {}
