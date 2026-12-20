package com.github.not.n0w.examer.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.ToString;

@Data
public class RefreshRequest {
    @NotBlank(message = "Refresh token is required")
    @ToString.Exclude
    private String refreshToken;
}
