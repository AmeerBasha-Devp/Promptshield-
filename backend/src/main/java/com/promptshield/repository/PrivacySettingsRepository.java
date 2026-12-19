package com.promptshield.repository;

import com.promptshield.entity.PrivacySettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PrivacySettingsRepository extends JpaRepository<PrivacySettings, UUID> {
    Optional<PrivacySettings> findByUser_Id(UUID userId);
}
