package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.CardProgressDto;
import com.github.not.n0w.examer.model.entity.CardAnswer;
import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.CardProgressId;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CardProgressService {
    private final CardProgressRepository cardProgressRepository;
    private final StudyDayRepository studyDayRepository;
    private final ExamAccess examAccess;
    private final StudyPlanner planner;

    @Transactional(readOnly = true)
    public CardProgressDto getProgress(Long examId, Long cardId) {
        var member = examAccess.requireCardReader(examId, cardId);
        var id = new CardProgressId(member.getId().userId(), cardId);
        var progress = cardProgressRepository.findById(id).orElseGet(CardProgress::new);
        return new CardProgressDto(cardId, id.userId(), progress.getCoef(),
                planner.reviewDates(member).apply(progress.getNextReview()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void updateProgress(CardAnswer answer) {
        var id = new CardProgressId(answer.getUser().getId(), answer.getCard().getId());
        CardProgress progress = cardProgressRepository.findById(id).orElseGet(() -> {
            cardProgressRepository.initializeForMember(answer.getCard().getExam().getId(), id.userId());
            return cardProgressRepository.findById(id).orElseThrow();
        });

        progress.recordGrade(answer.getGrade(), studyDayRepository.getToday(id.userId()));
    }
}
