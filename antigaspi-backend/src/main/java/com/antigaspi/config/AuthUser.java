package com.antigaspi.config;

import com.antigaspi.domain.Role;

public record AuthUser(Long id, Role role) {}
