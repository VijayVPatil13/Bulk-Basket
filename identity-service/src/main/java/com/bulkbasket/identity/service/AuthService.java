package com.bulkbasket.identity.service;

import com.bulkbasket.identity.dto.AuthDto.*;
import com.bulkbasket.identity.model.Role;
import com.bulkbasket.identity.model.User;
import com.bulkbasket.identity.repository.UserRepository;
import com.bulkbasket.identity.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req.email() == null || req.email().isBlank()) {
            throw new IllegalArgumentException("Email cannot be empty");
        }
        if (req.password() == null || req.password().isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        if (userRepository.existsByEmail(req.email().trim().toLowerCase())) {
            throw new IllegalArgumentException("Email is already registered: " + req.email());
        }

        Role role = req.role() != null ? req.role() : Role.RESIDENT;
        String buildingName = (req.buildingName() != null && !req.buildingName().isBlank())
                ? req.buildingName().trim()
                : "Palm Heights Community";

        User user = new User(
                req.email().trim().toLowerCase(),
                passwordEncoder.encode(req.password()),
                req.fullName() != null && !req.fullName().isBlank() ? req.fullName().trim() : "New User",
                role,
                buildingName,
                req.flatNumber() != null ? req.flatNumber().trim() : ""
        );

        User saved = userRepository.save(user);
        String token = jwtTokenProvider.generateToken(saved);
        UserDto dto = mapToDto(saved);
        return new AuthResponse(
                token,
                saved.getId(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getRole().name(),
                saved.getBuildingName(),
                saved.getFlatNumber(),
                dto
        );
    }

    public AuthResponse login(LoginRequest req) {
        if (req.email() == null || req.password() == null) {
            throw new IllegalArgumentException("Email and password are required");
        }

        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        String token = jwtTokenProvider.generateToken(user);
        UserDto dto = mapToDto(user);
        return new AuthResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getBuildingName(),
                user.getFlatNumber(),
                dto
        );
    }

    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        return mapToDto(user);
    }

    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + email));
        return mapToDto(user);
    }

    public UserDto mapToDto(User user) {
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getBuildingName(),
                user.getFlatNumber()
        );
    }
}
