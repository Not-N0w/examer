package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.annotations.Generated;

import java.time.Instant;

@Getter
@MappedSuperclass
public abstract class CreatedEntity extends BaseEntity {
    @Generated
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
