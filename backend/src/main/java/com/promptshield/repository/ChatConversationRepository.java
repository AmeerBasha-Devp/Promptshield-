package com.promptshield.repository;

import com.promptshield.entity.ChatConversation;
import com.promptshield.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {
    List<ChatConversation> findAllByUserOrderByUpdatedAtDesc(User user);
    Optional<ChatConversation> findByIdAndUser(UUID id, User user);
    long countByUser_Id(UUID userId);
}
