package com.codeguard.backend.service.impl;

import com.codeguard.backend.dto.request.RegisterRequest;
import com.codeguard.backend.dto.response.RegisterResponse;
import com.codeguard.backend.entity.Role;
import com.codeguard.backend.entity.User;
import com.codeguard.backend.repository.UserRepository;
import com.codeguard.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public RegisterResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .build();

        userRepository.save(user);

        return new RegisterResponse("User registered successfully");
    }
}