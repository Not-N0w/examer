package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.AuthResponse;
import com.github.not.n0w.examer.model.dto.UserDto;

public interface JwtService {
    AuthResponse generateTokens(UserDto user);
    String generateAccessToken(UserDto user);
    UserDto validateToken(String token, String type);
}
