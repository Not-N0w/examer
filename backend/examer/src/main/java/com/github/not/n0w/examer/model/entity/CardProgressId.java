package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record CardProgressId(Long userId, Long cardId) implements Serializable {}
