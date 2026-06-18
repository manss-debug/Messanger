package com.example.yetanotherchat.repository;

import com.example.yetanotherchat.domain.GroupMessage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMessageRepository extends JpaRepository<GroupMessage, Long> {

    List<GroupMessage> findByGroupChatIdOrderBySentAtAsc(Long groupChatId);

    Optional<GroupMessage> findTopByGroupChatIdOrderBySentAtDescIdDesc(Long groupChatId);

    void deleteByGroupChatId(Long groupChatId);
}
