package com.bulkbasket.identity.dto;

import com.bulkbasket.identity.model.Role;

public class AuthDto {

    public record RegisterRequest(
            String email,
            String password,
            String fullName,
            Role role,
            String buildingName,
            String flatNumber
    ) {}

    public record LoginRequest(
            String email,
            String password
    ) {}

    public record UserDto(
            Long id,
            String email,
            String fullName,
            Role role,
            String buildingName,
            String flatNumber
    ) {}

    public record AuthResponse(
            String token,
            Long id,
            String name,
            String email,
            String role,
            String buildingName,
            String flatNumber,
            UserDto user
    ) {}
}
