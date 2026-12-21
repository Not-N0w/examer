package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.CardAnswerMapper;
import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.dto.CardAnswerDto.Grade;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.CardAnswer;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.CardAnswerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CardAnswerService {
    private final CardAnswerRepository cardAnswerRepository;
    private final CardAnswerMapper cardAnswerMapper;
    private final CardProgressService cardProgressService;
    private final ExamAccess examAccess;

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public CardAnswerDto addAnswer(Long examId, Long cardId, Grade dto) {
        return recordAnswer(examAccess.requireStudent(examId), cardId, dto);
    }

    CardAnswerDto recordAnswer(ExamMember member, Long cardId, Grade dto) {
        Card card = examAccess.requireCard(member.getId().examId(), cardId);
        if (!StringUtils.hasText(card.getAnswer())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card has no answer");
        }

        CardAnswer answer = cardAnswerRepository.save(cardAnswerMapper.toEntity(dto, card, member.getUser()));
        cardProgressService.updateProgress(answer);
        return cardAnswerMapper.toDto(answer);
    }

    @Transactional(readOnly = true)
    public List<CardAnswerDto> getAnswers(Long examId, Long cardId) {
        Long userId = examAccess.requireCardReader(examId, cardId).getId().userId();
        return cardAnswerMapper.toDtos(cardAnswerRepository.findByCardIdAndUserIdOrderByAnsweredAtDescIdDesc(cardId, userId));
    }
}
