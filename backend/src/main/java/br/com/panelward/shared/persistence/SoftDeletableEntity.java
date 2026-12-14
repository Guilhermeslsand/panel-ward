package br.com.panelward.shared.persistence;

import jakarta.persistence.Column;

import jakarta.persistence.MappedSuperclass;

import java.time.Instant;
import java.util.Objects;

@MappedSuperclass
public abstract class SoftDeletableEntity extends AuditableEntity{

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public  Instant getDeletedAt(){
        return deletedAt;
    }

    public  boolean IsDeleted() {
        return  deletedAt != null;
    }

    public void markDeleted(Instant now) {
        Objects.requireNonNull(now,"now");

        if (deletedAt == null){
            deletedAt = now;
        }
    }

}

