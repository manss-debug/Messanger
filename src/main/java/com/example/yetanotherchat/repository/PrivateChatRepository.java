package com.example.yetanotherchat.repository;

import com.example.yetanotherchat.domain.PrivateChat;
import com.example.yetanotherchat.domain.UserEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrivateChatRepository extends JpaRepository<PrivateChat, Long> {

    Optional<PrivateChat> findByParticipantOneAndParticipantTwo(UserEntity participantOne, UserEntity participantTwo);

    List<PrivateChat> findByParticipantOneIdOrParticipantTwoIdOrderByCreatedAtDesc(Long participantOneId, Long participantTwoId);
}

