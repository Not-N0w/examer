package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.CardAnswerMapper;
import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.CardAnswer;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.CardAnswerRepository;
import com.github.not.n0w.examer.service.CardAnswerService;
import com.github.not.n0w.examer.service.CardProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CardAnswerServiceImpl implements CardAnswerService {
    private final CardAnswerRepository cardAnswerRepository;
    private final CardAnswerMapper cardAnswerMapper;
    private final CardProgressService cardProgressService;
    private final ExamAccess examAccess;

    @Override
    @Transactional
    public CardAnswerDto addAnswer(Long examId, Long cardId, CardAnswerDto dto) {
        ExamMember member = examAccess.lockMember(examId);
        if (member.getExam().getStage() != Exam.Stage.STUDYING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is not in the studying stage");
        }
        Card card = examAccess.requireCard(examId, cardId);
        if (!StringUtils.hasText(card.getAnswer())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card has no answer");
        }

        CardAnswer answer = cardAnswerRepository.save(cardAnswerMapper.toEntity(dto, card, member.getUser()));
        cardProgressService.updateProgress(answer);
        return cardAnswerMapper.toDto(answer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardAnswerDto> getAnswers(Long examId, Long cardId) {
        Long userId = examAccess.requireCardReader(examId, cardId);
        return cardAnswerMapper.toDtos(cardAnswerRepository.findHistory(cardId, userId));
    }
}
