package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.CardAnswer;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

@RepositoryRestResource(exported = false)
public interface CardAnswerRepository extends CrudRepository<CardAnswer, Long> {
}
