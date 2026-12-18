package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.config.JwtProperties;
import com.github.not.n0w.examer.mapper.UserMapper;
import com.github.not.n0w.examer.model.dto.AuthResponse;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.repository.UserRepository;
import com.github.not.n0w.examer.service.JwtService;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtServiceImpl implements JwtService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final JwtProperties jwtProperties;
    private final SecretKey secretKey;

    @Override
    public AuthResponse generateTokens(UserDto user) {
        return new AuthResponse(
                generateAccessToken(user),
                generateToken(user, "refresh", jwtProperties.getRefreshTtlSec())
        );
    }

    @Override
    public String generateAccessToken(UserDto user) {
        return generateToken(user, "access", jwtProperties.getAccessTtlSec());
    }

    private String generateToken(UserDto user, String type, int ttlSeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer("examer")
                .subject(user.getLogin())
                .id(UUID.randomUUID().toString())
                .claim("uid", user.getId())
                .claim("type", type)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    @Override
    public UserDto validateToken(String token, String type) {
        var claims = Jwts.parser()
                .sig().clear().add(Jwts.SIG.HS256).and()
                .verifyWith(secretKey)
                .requireIssuer("examer")
                .require("type", type)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long id = claims.get("uid", Long.class);
        if (id == null || claims.getExpiration() == null) {
            throw new JwtException("Invalid token claims");
        }

        return userRepository.findById(id)
                .filter(user -> user.getLogin().equals(claims.getSubject()))
                .map(userMapper::toDto)
                .orElseThrow(() -> new JwtException("Invalid token user"));
    }
}
