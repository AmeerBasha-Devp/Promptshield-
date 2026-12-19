package com.promptshield.repository;

import com.promptshield.entity.EncryptedPiiMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EncryptedPiiMappingRepository extends JpaRepository<EncryptedPiiMapping, UUID> {
    Optional<EncryptedPiiMapping> findByIdAndOwnerIdAndExpiresAtAfter(UUID id, UUID ownerId, Instant now);

    @Modifying
    @Query("delete from EncryptedPiiMapping m where m.expiresAt <= :now")
    int deleteExpired(Instant now);

    @Modifying
    @Query("delete from EncryptedPiiMapping m where m.conversationId = :conversationId")
    int deleteForConversation(UUID conversationId);
}
