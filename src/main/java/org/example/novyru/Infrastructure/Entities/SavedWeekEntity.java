package org.example.novyru.Infrastructure.Entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "saved_week")
@Getter
public class SavedWeekEntity {
    @Embeddable
    public record Key(@Column(name = "user_id") int userId,
                      @Column(name = "week_start") LocalDate weekStart) implements Serializable {}

    public SavedWeekEntity() {}

    public SavedWeekEntity(Key id) {
        this.id = id;
        this.savedAt = Instant.now();
    }

    @EmbeddedId
    private Key id;

    @Column(name = "folder_name")
    private String folderName;

    @Column(name = "saved_at", nullable = false)
    private Instant savedAt;
}
