package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.CardMapper;
import com.github.not.n0w.examer.model.dto.CardDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.CardRepository;
import com.github.not.n0w.examer.service.CardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
@RequiredArgsConstructor
public class CardServiceImpl implements CardService {
    private final CardRepository cardRepository;
    private final CardProgressRepository cardProgressRepository;
    private final ExamAccess examAccess;
    private final CardMapper cardMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CardDto> getCards(Long examId, String search) {
        examAccess.requireMember(examId);
        return cardMapper.toDtos(cardRepository.findCards(examId, search == null ? "" : search.strip()));
    }

    @Override
    @Transactional(readOnly = true)
    public CardDto getCard(Long examId, Long cardId) {
        examAccess.requireMember(examId);
        return cardRepository.findByIdAndExam_Id(cardId, examId)
                .map(cardMapper::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found in exam"));
    }

    @Override
    public CardDto addCard(Long examId, CardDto dto) {
        ExamMember member = requireCardAccess(examId);
        validateQuestion(dto.getQuestion());

        Card card = cardRepository.save(cardMapper.toEntity(dto, member));
        cardProgressRepository.initializeForCard(examId, card.getId());
        return cardMapper.toDto(card);
    }

    @Override
    public CardDto updateCard(Long examId, Long cardId, CardDto dto) {
        ExamMember member = requireCardAccess(examId);
        Card card = examAccess.requireCard(examId, cardId);

        if (dto.getQuestion() != null) {
            validateQuestion(dto.getQuestion());
        }
        boolean questionChanged = dto.getQuestion() != null && !dto.getQuestion().equals(card.getQuestion());
        boolean minutesChanged = dto.getMinutesToLearn() != null
                && dto.getMinutesToLearn() != card.getMinutesToLearn();
        boolean firstAnswer = member.getExam().getStage() == Exam.Stage.FILLING
                && !StringUtils.hasText(card.getAnswer()) && StringUtils.hasText(dto.getAnswer());

        if (!member.canModerate() && (!firstAnswer || questionChanged || minutesChanged)) {
            throw new AccessDeniedException("Members can only fill in a missing answer");
        }

        String oldAnswer = card.getAnswer();
        cardMapper.updateEntity(dto, card);

        if (questionChanged || (!firstAnswer && !Objects.equals(oldAnswer, card.getAnswer()))) {
            card.setFixed(true);
            cardProgressRepository.resetForCard(cardId);
        }
        return cardMapper.toDto(card);
    }

    @Override
    public void deleteCard(Long examId, Long cardId) {
        ExamMember member = requireCardAccess(examId);
        if (!member.canModerate()) {
            throw new AccessDeniedException("Only the owner or a moderator can delete cards");
        }
        cardRepository.delete(examAccess.requireCard(examId, cardId));
    }

    private ExamMember requireCardAccess(Long examId) {
        ExamMember member = examAccess.lockMember(examId);
        examAccess.requireOpenExam(member.getExam());
        if (member.getExam().getStage() == Exam.Stage.STUDYING && !member.canModerate()) {
            throw new AccessDeniedException("Only the owner or a moderator can change cards during studying");
        }
        return member;
    }

    private void validateQuestion(String question) {
        if (!StringUtils.hasText(question)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Question is required");
        }
    }
}
