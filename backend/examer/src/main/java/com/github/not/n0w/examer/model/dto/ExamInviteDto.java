package com.github.not.n0w.examer.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ExamInviteDto {
    private String inviteCode;
    private String inviteUrl;
}
