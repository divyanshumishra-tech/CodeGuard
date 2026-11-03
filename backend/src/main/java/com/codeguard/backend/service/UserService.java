package com.codeguard.backend.service;

import com.codeguard.backend.dto.request.RegisterRequest;
import com.codeguard.backend.dto.response.RegisterResponse;

public interface UserService {

    RegisterResponse register(RegisterRequest request);

}