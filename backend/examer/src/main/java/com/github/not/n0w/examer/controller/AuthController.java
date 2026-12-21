package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.AuthRequest;
import com.github.not.n0w.examer.model.dto.AuthResponse;
import com.github.not.n0w.examer.model.dto.RefreshRequest;
import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.service.AuthService;
import com.github.not.n0w.examer.service.EmailVerificationService;
import com.github.not.n0w.examer.service.ExamMemberService;
import com.github.not.n0w.examer.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
    private final UserService userService;
    private final ExamMemberService examMemberService;
    private final EmailVerificationService verification;

    public record RegistrationCodeRequest(@NotBlank @Size(max = 50) String login,
                                          @NotBlank @Email @Size(max = 255) String email) {}

    public record EmailCode(@NotBlank @Pattern(regexp = "[0-9]{6}") String code) {}

    @SecurityRequirements
    @PostMapping("/public/register/code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestRegistrationCode(@Valid @RequestBody RegistrationCodeRequest request) {
        verification.sendRegistrationCode(request.login(), request.email());
    }

    @PostMapping("/me/email/code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestEmailCode(@AuthenticationPrincipal UserDto user) {
        if (!user.isEmailVerified()) verification.sendCode(user.getEmail(), user.getId());
    }

    @PostMapping("/me/email/verify")
    public UserDto verifyEmail(@AuthenticationPrincipal UserDto user, @Valid @RequestBody EmailCode request) {
        return userService.verifyEmail(user.getId(), request.code());
    }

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
        return authService.refreshToken(req.getRefreshToken());
    }

    @GetMapping("/me")
    public UserDto getCurrentUser(@AuthenticationPrincipal UserDto user) {
        return user;
    }

    public record RemindersRequest(@NotNull Boolean enabled) {}

    @PatchMapping("/me/reminders")
    public UserDto updateReminders(@AuthenticationPrincipal UserDto user, @Valid @RequestBody RemindersRequest request) {
        return userService.updateReminders(user.getId(), request.enabled());
    }

    public record TimezoneRequest(String timezone) {}

    @PatchMapping("/me/timezone")
    public UserDto updateTimezone(@AuthenticationPrincipal UserDto user, @RequestBody TimezoneRequest request) {
        return userService.updateTimezone(user.getId(), request.timezone());
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount() {
        examMemberService.deleteAccount();
    }

    @GetMapping("/name")
    public String getLogin(Principal principal) {
        return principal.getName();
    }
}
