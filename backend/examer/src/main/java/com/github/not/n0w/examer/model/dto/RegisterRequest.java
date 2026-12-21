package com.github.not.n0w.examer.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest extends AuthRequest {
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email")
    @Size(max = 255, message = "Email is too long")
    private String email;

    private boolean remindersEnabled;

    @NotBlank
    @Pattern(regexp = "[0-9]{6}")
    private String code;

    @NotBlank
    @Size(max = 64)
    private String timezone = "Europe/Moscow";
}
