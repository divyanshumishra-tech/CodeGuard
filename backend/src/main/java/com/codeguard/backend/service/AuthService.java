package com.codeguard.backend.service;

import com.codeguard.backend.dto.request.LoginRequest;
import com.codeguard.backend.dto.response.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);

}