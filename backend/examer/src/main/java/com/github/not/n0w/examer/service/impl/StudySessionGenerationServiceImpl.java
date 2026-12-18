package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudySessionStep;
import com.github.not.n0w.examer.repository.StudySessionStepRepository;
import com.github.not.n0w.examer.service.StudySessionGenerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class StudySessionGenerationServiceImpl implements StudySessionGenerationService {
    private final StudySessionStepRepository stepRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void generateSession(PlanItem item) {
        if (item.getSessionStep() != null) {
            return;
        }

        int cards = stepRepository.generateSteps(item.getId(), item.getReviewCards(), item.getNewCards()) / 2;
        if (cards == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No cards to study today");
        }

        int planned = item.cardCount();
        if (cards < planned) {
            int reviews = stepRepository.countByPlanItem_IdAndPhase(item.getId(), StudySessionStep.Phase.REVIEW);
            item.setReviewCards(reviews);
            item.setNewCards(cards - reviews);
            item.setMinutes(item.getMinutes() * cards / planned);
        }
        item.setSessionStep(1);
    }
}
