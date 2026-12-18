package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.AuthResponse;
import com.github.not.n0w.examer.model.dto.RegisterRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse authenticate(String login, String password);
    AuthResponse refreshToken(String refreshToken);
}
