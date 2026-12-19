package com.genius.cueApply.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "run_ownerships", indexes = {
        @Index(name = "idx_run_ownership_candidate", columnList = "candidateId")
})
@Getter
@Setter
@RequiredArgsConstructor
public class RunOwnership {

    @Id
    @Column(nullable = false, updatable = false)
    private String runId;

    @Column(nullable = false, updatable = false)
    private String candidateId;

    @Column
    private String applicationId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
