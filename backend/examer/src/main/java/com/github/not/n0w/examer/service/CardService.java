package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.CardMapper;
import com.github.not.n0w.examer.model.dto.CardDto;
import com.github.not.n0w.examer.model.dto.CardDto.CardInput;
import com.github.not.n0w.examer.model.dto.CardStatsDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.CardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
@RequiredArgsConstructor
public class CardService {
    private final CardRepository cardRepository;
    private final CardProgressRepository cardProgressRepository;
    private final ExamAccess examAccess;
    private final StudyPlanner planner;
    private final CardMapper cardMapper;

    @Transactional(readOnly = true)
    public List<CardDto> getCards(Long examId, String search) {
        examAccess.requireMember(examId);
        return cardMapper.toDtos(cardRepository.findCards(examId, search.strip()));
    }

    @Transactional(readOnly = true)
    public List<CardStatsDto> getCardStats(Long examId) {
        ExamMember member = examAccess.requireMember(examId);
        var stats = cardProgressRepository.getCardStats(member.getId().userId(), examId);
        var reviewDates = planner.reviewDates(member);
        for (var card : stats) {
            card.setNextReview(reviewDates.apply(card.getNextReview()));
        }
        return stats;
    }

    @Transactional(readOnly = true)
    public CardDto getCard(Long examId, Long cardId) {
        examAccess.requireMember(examId);
        return cardRepository.findByIdAndExam_Id(cardId, examId)
                .map(cardMapper::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found in exam"));
    }

    public int importQuestions(Long examId, String text) {
        ExamMember member = requireCardAccess(examId);
        List<String> questions = text.replace("\uFEFF", "").lines()
                .map(String::strip).filter(s -> !s.isEmpty()).toList();
        if (questions.isEmpty() || text.indexOf(0) >= 0 || text.contains("\uFFFD")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected questions in UTF-8");
        }
        for (String question : questions) {
            saveCard(member, new CardInput(question, null, null));
        }
        return questions.size();
    }

    @Transactional(readOnly = true)
    public String exportCards(Long examId) {
        return getCards(examId, "").stream()
                .map(card -> card.question() + "\n" + Objects.toString(card.answer(), ""))
                .collect(Collectors.joining("\n\n"));
    }

    public CardDto addCard(Long examId, CardInput dto) {
        return saveCard(requireCardAccess(examId), dto);
    }

    private CardDto saveCard(ExamMember member, CardInput dto) {
        Long examId = member.getId().examId();
        validateQuestion(dto.question());

        Card card = cardRepository.save(cardMapper.toEntity(dto, member));
        cardProgressRepository.initializeForCard(examId, card.getId());
        return cardMapper.toDto(card);
    }

    public CardDto updateCard(Long examId, Long cardId, CardInput dto) {
        ExamMember member = requireCardAccess(examId);
        Card card = examAccess.requireCard(examId, cardId);

        if (dto.question() != null) {
            validateQuestion(dto.question());
        }
        boolean questionChanged = dto.question() != null && !dto.question().equals(card.getQuestion());
        boolean minutesChanged = dto.minutesToLearn() != null
                && dto.minutesToLearn() != card.getMinutesToLearn();
        boolean firstAnswer = member.getExam().getStage() == Exam.Stage.FILLING
                && !StringUtils.hasText(card.getAnswer()) && StringUtils.hasText(dto.answer());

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

    public void deleteCard(Long examId, Long cardId) {
        ExamMember member = requireCardAccess(examId);
        if (!member.canModerate()) {
            throw new AccessDeniedException("Only the owner or a moderator can delete cards");
        }
        cardRepository.delete(examAccess.requireCard(examId, cardId));
    }

    private ExamMember requireCardAccess(Long examId) {
        ExamMember member = examAccess.requireMember(examId);
        examAccess.requireOpenExam(member);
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
