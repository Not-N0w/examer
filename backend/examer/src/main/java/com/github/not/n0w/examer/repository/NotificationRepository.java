package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Notification;
import org.springframework.data.repository.CrudRepository;

public interface NotificationRepository extends CrudRepository<Notification, Long> {
}
