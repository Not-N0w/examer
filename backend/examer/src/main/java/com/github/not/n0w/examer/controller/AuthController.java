package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.AuthRequest;
import com.github.not.n0w.examer.model.dto.AuthResponse;
import com.github.not.n0w.examer.model.dto.RefreshRequest;
import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.service.AuthService;
import com.github.not.n0w.examer.service.EmailVerificationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/public")
@SecurityRequirements
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;
    private final EmailVerificationService verification;

    public record RegistrationCodeRequest(@NotBlank @Size(max = 50) String login,
                                          @NotBlank @Email @Size(max = 255) String email) {}

    @PostMapping("/register/code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestRegistrationCode(@Valid @RequestBody RegistrationCodeRequest request) {
        verification.sendRegistrationCode(request.login(), request.email());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        return auth.authenticate(request.getLogin(), request.getPassword());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return auth.refreshToken(request.refreshToken());
    }
}
