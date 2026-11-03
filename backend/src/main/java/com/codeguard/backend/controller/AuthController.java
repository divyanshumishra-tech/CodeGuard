
package com.codeguard.backend.controller;

import com.codeguard.backend.dto.request.LoginRequest;
import com.codeguard.backend.dto.request.RegisterRequest;
import com.codeguard.backend.dto.response.LoginResponse;
import com.codeguard.backend.dto.response.RegisterResponse;
import com.codeguard.backend.dto.response.UserProfileResponse;
import com.codeguard.backend.entity.User;
import com.codeguard.backend.repository.UserRepository;
import com.codeguard.backend.service.AuthService;
import com.codeguard.backend.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthService authService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = userService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getCurrentUser(
            Authentication authentication) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User profile not found"
                ));

        return ResponseEntity.ok(
                UserProfileResponse.from(user)
        );
    }
}
