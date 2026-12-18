package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Notification;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

@RepositoryRestResource(exported = false)
public interface NotificationRepository extends CrudRepository<Notification, Long> {
}
