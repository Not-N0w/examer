package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.UserMapper;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvatarService {
    private static final String BUCKET = "avatars";

    private final MinioClient minio;
    private final UserRepository users;
    private final UserMapper mapper;
    private final ExamAccess access;
    private final ExamMemberRepository members;

    @Transactional
    public UserDto upload(MultipartFile file) {
        byte[] image = AvatarImage.read(file);
        String key = UUID.randomUUID() + ".png";
        var user = users.lockById(access.currentUserId()).orElseThrow();
        try {
            minio.putObject(PutObjectArgs.builder().bucket(BUCKET).object(key)
                    .stream(new ByteArrayInputStream(image), image.length, -1)
                    .contentType("image/png").build());
        } catch (Exception e) {
            throw unavailable(e);
        }
        cleanupAfterTransaction(user.getAvatarObjectKey(), key);
        user.setAvatarObjectKey(key);
        return mapper.toDto(user);
    }

    @Transactional
    public UserDto remove() {
        var user = users.lockById(access.currentUserId()).orElseThrow();
        cleanupAfterTransaction(user.getAvatarObjectKey(), null);
        user.setAvatarObjectKey(null);
        return mapper.toDto(user);
    }

    private void cleanupAfterTransaction(String previous, String uploaded) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_UNKNOWN) return;
                String key = status == STATUS_COMMITTED ? previous : uploaded;
                if (key == null) return;
                try {
                    minio.removeObject(RemoveObjectArgs.builder().bucket(BUCKET).object(key).build());
                } catch (Exception e) {
                    log.warn("Could not remove unused avatar {}", key, e);
                }
            }
        });
    }

    @Transactional(readOnly = true)
    public byte[] memberAvatar(Long examId, Long userId) {
        var viewer = access.requireMember(examId);
        var member = members.findById(new ExamMemberId(userId, examId))
                .filter(m -> !m.isBlocked() || viewer.isOwner())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return read(member.getUser().getAvatarObjectKey());
    }

    public byte[] read(String key) {
        if (key == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        try (var object = minio.getObject(GetObjectArgs.builder().bucket(BUCKET).object(key).build())) {
            return object.readAllBytes();
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            throw unavailable(e);
        } catch (Exception e) {
            throw unavailable(e);
        }
    }

    private ResponseStatusException unavailable(Exception cause) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Avatar storage unavailable", cause);
    }
}
