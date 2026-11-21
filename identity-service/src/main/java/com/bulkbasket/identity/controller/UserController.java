package com.bulkbasket.identity.controller;

import com.bulkbasket.identity.dto.AuthDto.UserDto;
import com.bulkbasket.identity.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> getMe(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Email", required = false) String userEmailHeader
    ) {
        if (userIdHeader != null && !userIdHeader.isBlank()) {
            return ResponseEntity.ok(authService.getUserById(Long.parseLong(userIdHeader)));
        }
        if (userEmailHeader != null && !userEmailHeader.isBlank()) {
            return ResponseEntity.ok(authService.getUserByEmail(userEmailHeader));
        }
        return ResponseEntity.badRequest().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(authService.getUserById(id));
    }
}
