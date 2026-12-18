package com.genius.cueApply.repository;

import com.genius.cueApply.model.RunOwnership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RunOwnershipRepository extends JpaRepository<RunOwnershipRepository, String> {
    Optional<RunOwnership> findByApplicationId(String applicationId);
}