package com.github.not.n0w.examer.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PlanItemDto {
    private int newCards;
    private int reviewCards;
    private int minutesPerCard;

    public int cardCount() {
        return newCards + reviewCards;
    }

    public int minutes() {
        return cardCount() * minutesPerCard;
    }

    public PlanItemDto limitTo(int availableMinutes) {
        if (minutesPerCard == 0 || cardCount() <= availableMinutes / minutesPerCard) {
            return this;
        }
        int capacity = availableMinutes / minutesPerCard;
        int reviews = Math.min(capacity, reviewCards);
        return new PlanItemDto(capacity - reviews, reviews, minutesPerCard);
    }
}
