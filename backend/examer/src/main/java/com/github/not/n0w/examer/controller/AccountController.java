package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.service.EmailVerificationService;
import com.github.not.n0w.examer.service.ExamMemberService;
import com.github.not.n0w.examer.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AccountController {
    private final UserService users;
    private final ExamMemberService memberships;
    private final EmailVerificationService verification;

    public record EmailCode(@NotBlank @Pattern(regexp = "[0-9]{6}") String code) {}
    public record RemindersRequest(@NotNull Boolean enabled) {}
    public record TimezoneRequest(String timezone) {}

    @PostMapping("/me/email/code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestEmailCode(@AuthenticationPrincipal UserDto user) {
        if (!user.isEmailVerified()) verification.sendCode(user.getEmail(), user.getId());
    }

    @PostMapping("/me/email/verify")
    public UserDto verifyEmail(@AuthenticationPrincipal UserDto user, @Valid @RequestBody EmailCode request) {
        return users.verifyEmail(user.getId(), request.code());
    }

    @GetMapping("/me")
    public UserDto getCurrentUser(@AuthenticationPrincipal UserDto user) {
        return user;
    }

    @PatchMapping("/me/reminders")
    public UserDto updateReminders(@AuthenticationPrincipal UserDto user, @Valid @RequestBody RemindersRequest request) {
        return users.updateReminders(user.getId(), request.enabled());
    }

    @PatchMapping("/me/timezone")
    public UserDto updateTimezone(@AuthenticationPrincipal UserDto user, @RequestBody TimezoneRequest request) {
        return users.updateTimezone(user.getId(), request.timezone());
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount() {
        memberships.deleteAccount();
    }

    @GetMapping("/name")
    public String getLogin(Principal principal) {
        return principal.getName();
    }
}
