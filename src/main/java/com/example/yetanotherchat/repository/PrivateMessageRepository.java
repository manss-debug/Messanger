package com.example.yetanotherchat.repository;

import com.example.yetanotherchat.domain.PrivateMessage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrivateMessageRepository extends JpaRepository<PrivateMessage, Long> {

    List<PrivateMessage> findByChatIdOrderBySentAtAsc(Long chatId);

    Optional<PrivateMessage> findTopByChatIdOrderBySentAtDescIdDesc(Long chatId);
}
