package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.ExamMapper;
import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.CardRepository;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.ExamRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import com.github.not.n0w.examer.service.ExamService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

@Service
@Validated
@RequiredArgsConstructor
public class ExamServiceImpl implements ExamService {
    private final ExamRepository examRepository;
    private final ExamMemberRepository examMemberRepository;
    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final ExamAccess examAccess;
    private final ExamMapper examMapper;

    @Override
    @Transactional
    public ExamDto createExam(ExamDto dto) {
        var owner = userRepository.findById(examAccess.currentUserId())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        Exam exam = examRepository.save(examMapper.toEntity(dto, owner));

        ExamMember member = new ExamMember();
        member.setExam(exam);
        member.setUser(owner);
        member.setRole(ExamMember.Role.OWNER);
        member.setPriority(examMemberRepository.getNextPriority(owner.getId()));
        examMemberRepository.save(member);

        return examMapper.toDto(exam);
    }

    @Override
    @Transactional
    public ExamDto nextStage(Long examId) {
        ExamMember member = examAccess.requireActiveMember(examId);
        Exam exam = member.getExam();
        if (member.getRole() != ExamMember.Role.OWNER || !exam.getOwner().getId().equals(member.getId().userId())) {
            throw new AccessDeniedException("Only the owner can change the exam stage");
        }

        switch (exam.getStage()) {
            case FILLING -> {
                if (cardRepository.countFilledCards(examId) < 10) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "At least 10 answered cards are required");
                }
                exam.setStage(Exam.Stage.STUDYING);
            }
            case STUDYING -> exam.setStage(Exam.Stage.FINISHED);
            case FINISHED -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is already finished");
        }
        return examMapper.toDto(exam);
    }
}
