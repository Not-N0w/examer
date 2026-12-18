package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.CardProgressMapper;
import com.github.not.n0w.examer.model.dto.CardProgressDto;
import com.github.not.n0w.examer.model.entity.CardAnswer;
import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.CardProgressId;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.service.CardProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class CardProgressServiceImpl implements CardProgressService {
    private final CardProgressRepository cardProgressRepository;
    private final StudyDayRepository studyDayRepository;
    private final CardProgressMapper cardProgressMapper;
    private final ExamAccess examAccess;

    @Override
    @Transactional(readOnly = true)
    public CardProgressDto getProgress(Long examId, Long cardId) {
        Long userId = examAccess.requireCardReader(examId, cardId);
        var id = new CardProgressId(userId, cardId);
        return cardProgressMapper.toDto(id, cardProgressRepository.findById(id).orElseGet(CardProgress::new));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void updateProgress(CardAnswer answer) {
        var id = new CardProgressId(answer.getUser().getId(), answer.getCard().getId());
        CardProgress progress = cardProgressRepository.findById(id).orElseGet(() -> {
            cardProgressRepository.initializeForMember(answer.getCard().getExam().getId(), id.userId());
            return cardProgressRepository.findById(id).orElseThrow();
        });

        LocalDate today = studyDayRepository.getToday(id.userId());
        LocalDate nextReview = progress.getNextReview();
        boolean isNew = nextReview == null && progress.getCoef().signum() == 0;
        BigDecimal grade = answer.getGrade();
        progress.setCoef(isNew ? grade
                : progress.getCoef().add(grade).divide(BigDecimal.TWO, 3, RoundingMode.HALF_UP));

        if (isNew || grade.compareTo(BigDecimal.ONE) < 0) {
            progress.setNextReview(today.plusDays(1));
        } else if (nextReview != null && !nextReview.isAfter(today)) {
            progress.setNextReview(null);
        }
    }
}
