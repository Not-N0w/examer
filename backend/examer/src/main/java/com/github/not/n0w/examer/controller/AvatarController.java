package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.service.AvatarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AvatarController {
    private final AvatarService avatars;

    @PostMapping("/auth/me/avatar")
    public UserDto upload(@RequestParam("file") MultipartFile file) {
        return avatars.upload(file);
    }

    @DeleteMapping("/auth/me/avatar")
    public UserDto remove() {
        return avatars.remove();
    }

    @GetMapping("/auth/me/avatar")
    public ResponseEntity<byte[]> myAvatar(@AuthenticationPrincipal UserDto user) {
        return image(avatars.read(user.getAvatarObjectKey()));
    }

    @GetMapping("/exams/{examId}/members/{userId}/avatar")
    public ResponseEntity<byte[]> memberAvatar(@PathVariable Long examId, @PathVariable Long userId) {
        return image(avatars.memberAvatar(examId, userId));
    }

    private ResponseEntity<byte[]> image(byte[] bytes) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(bytes);
    }
}
