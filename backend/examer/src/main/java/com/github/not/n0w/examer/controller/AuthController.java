package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.AuthRequest;
import com.github.not.n0w.examer.model.dto.AuthResponse;
import com.github.not.n0w.examer.model.dto.RefreshRequest;
import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @SecurityRequirements
    @PostMapping("/public/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest req) {
        return authService.authenticate(req.getLogin(), req.getPassword());
    }

    @SecurityRequirements
    @PostMapping("/public/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @SecurityRequirements
    @PostMapping("/public/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return new AuthResponse(authService.refreshToken(req.getRefreshToken()), req.getRefreshToken());
    }

    @GetMapping("/me")
    public UserDto getCurrentUser(@AuthenticationPrincipal UserDto user) {
        return user;
    }

    @GetMapping("/name")
    public String getLogin(Principal principal) {
        return principal.getName();
    }
}
