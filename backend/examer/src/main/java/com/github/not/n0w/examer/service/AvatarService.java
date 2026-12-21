package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.UserMapper;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import com.github.not.n0w.examer.model.entity.User;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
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

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public UserDto upload(MultipartFile file) {
        var user = users.findById(access.currentUserId()).orElseThrow();
        byte[] image = png(file);
        String key = UUID.randomUUID() + ".png";
        try {
            try {
                putAvatar(key, image);
            } catch (ErrorResponseException e) {
                if (!"NoSuchBucket".equals(e.errorResponse().code())) throw e;
                createBucket();
                putAvatar(key, image);
            }
        } catch (Exception e) {
            throw unavailable(e);
        }
        return replace(user, key);
    }

    private void putAvatar(String key, byte[] image) throws Exception {
        minio.putObject(PutObjectArgs.builder().bucket(BUCKET).object(key)
                .stream(new ByteArrayInputStream(image), image.length, -1)
                .contentType("image/png").build());
    }

    private void createBucket() throws Exception {
        try {
            minio.makeBucket(MakeBucketArgs.builder().bucket(BUCKET).build());
        } catch (ErrorResponseException e) {
            if (!"BucketAlreadyOwnedByYou".equals(e.errorResponse().code())) throw e;
        }
    }

    private byte[] png(MultipartFile file) {
        try (var stream = file.getInputStream();
             var input = new MemoryCacheImageInputStream(stream);
             var bytes = new ByteArrayOutputStream();
             var output = new MemoryCacheImageOutputStream(bytes)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException();
            var reader = readers.next();
            try {
                reader.setInput(input);
                String format = reader.getFormatName();
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (!"png".equalsIgnoreCase(format) && !"jpeg".equalsIgnoreCase(format)
                        || width > 8192 || height > 8192 || (long) width * height > 20_000_000) {
                    throw new IOException();
                }
                var params = reader.getDefaultReadParam();
                int scale = Math.ceilDiv(Math.max(width, height), 256);
                params.setSourceSubsampling(scale, scale, 0, 0);
                ImageIO.write(reader.read(0, params), "png", output);
                output.flush();
                return bytes.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a PNG or JPEG image");
        }
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public UserDto remove() {
        return replace(users.findById(access.currentUserId()).orElseThrow(), null);
    }

    private UserDto replace(User user, String uploaded) {
        String previous = user.getAvatarObjectKey();
        user.setAvatarObjectKey(uploaded);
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
        return mapper.toDto(user);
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
