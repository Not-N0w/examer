package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.UserMapper;
import com.github.not.n0w.examer.model.UserPrincipal;
import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.model.entity.User;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneId;
import java.util.Locale;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final ExamMemberRepository members;
    private final StudyDayService studyDays;
    private final StudyDayRepository studyDayRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserDto addUser(RegisterRequest request) {
        validateTimezone(request.getTimezone());
        request.setEmail(request.getEmail().toLowerCase(Locale.ROOT));
        if (userRepository.existsByLoginOrEmailIgnoreCase(request.getLogin(), request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Login or email is already in use");
        }
        String passwordHash = passwordEncoder.encode(request.getPassword());
        User user = userMapper.toEntity(request, passwordHash);
        return userMapper.toDto(userRepository.save(user));
    }

    private void validateTimezone(String timezone) {
        if (timezone == null || !ZoneId.getAvailableZoneIds().contains(timezone)
                || !userRepository.supportsTimezone(timezone)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid timezone");
        }
    }

    @Transactional
    public UserDto updateTimezone(Long userId, String timezone) {
        validateTimezone(timezone);
        User user = userRepository.findById(userId).orElseThrow();
        if (!user.getTimezone().equals(timezone)) {
            user.setTimezone(timezone);
            userRepository.flush();
            studyDayRepository.clearUnstartedFutureDays(userId);
            var affected = new TreeSet<>(members.findStudentsOfOwner(userId));
            affected.add(userId);
            affected.forEach(studyDays::generatePlan);
        }
        return userMapper.toDto(user);
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return new UserPrincipal(userMapper.toDto(user), user.getPasswordHash());
    }
}
