package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Setter;

@Data
@MappedSuperclass
public abstract class BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BaseEntity entity
                && getId() != null && getId().equals(entity.getId());
    }

    @Override
    public int hashCode() {
        return BaseEntity.class.hashCode();
    }
}
