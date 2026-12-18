package com.github.not.n0w.examer.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.ToString;

@Data
@AllArgsConstructor
public class AuthResponse {
    @ToString.Exclude
    private String accessToken;

    @ToString.Exclude
    private String refreshToken;
}
