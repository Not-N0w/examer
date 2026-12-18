package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.UserMapper;
import com.github.not.n0w.examer.model.UserPrincipal;
import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.model.entity.User;
import com.github.not.n0w.examer.repository.UserRepository;
import com.github.not.n0w.examer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDto addUser(RegisterRequest request) {
        String passwordHash = passwordEncoder.encode(request.getPassword());
        User user = userMapper.toEntity(request, passwordHash);
        return userMapper.toDto(userRepository.save(user));
    }

    @Override
    public User getUserByLogin(String login) {
        return userRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        User user = getUserByLogin(login);
        return new UserPrincipal(userMapper.toDto(user), user.getPasswordHash());
    }
}
