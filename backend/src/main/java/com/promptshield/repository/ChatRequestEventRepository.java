package com.promptshield.repository;

import com.promptshield.entity.ChatRequestEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.time.Instant;
import java.util.UUID;

public interface ChatRequestEventRepository extends JpaRepository<ChatRequestEvent, UUID> {
    long countByOwnerIdAndStatus(UUID ownerId, ChatRequestEvent.Status status);
    List<ChatRequestEvent> findTop10ByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    @Query("select coalesce(sum(e.piiCount), 0) from ChatRequestEvent e where e.ownerId = :ownerId")
    long sumPiiCountByOwnerId(UUID ownerId);

    @Query("select e.modelId, count(e) from ChatRequestEvent e " +
            "where e.ownerId = :ownerId and e.status = :status " +
            "group by e.modelId order by count(e) desc")
    List<Object[]> countByModelAndStatus(UUID ownerId, ChatRequestEvent.Status status);

    @Modifying
    long deleteByConversationId(UUID conversationId);

    @Modifying
    long deleteByCreatedAtBefore(Instant cutoff);
}
