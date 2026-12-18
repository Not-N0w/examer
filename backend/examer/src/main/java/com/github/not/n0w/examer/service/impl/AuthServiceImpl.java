package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.model.UserPrincipal;
import com.github.not.n0w.examer.model.dto.AuthResponse;
import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.service.AuthService;
import com.github.not.n0w.examer.service.JwtService;
import com.github.not.n0w.examer.service.UserService;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final JwtService jwtService;
    private final AuthenticationManager authManager;
    private final UserService userService;

    @Override
    public AuthResponse register(RegisterRequest request) {
        return jwtService.generateTokens(userService.addUser(request));
    }

    @Override
    public AuthResponse authenticate(String login, String password) {
        var auth = authManager.authenticate(new UsernamePasswordAuthenticationToken(login, password));
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        return jwtService.generateTokens(principal.getUser());
    }

    @Override
    public String refreshToken(String refreshToken) {
        try {
            return jwtService.generateAccessToken(jwtService.validateToken(refreshToken, "refresh"));
        } catch (JwtException | IllegalArgumentException e) {
            throw new BadCredentialsException("Invalid refresh token", e);
        }
    }
}
