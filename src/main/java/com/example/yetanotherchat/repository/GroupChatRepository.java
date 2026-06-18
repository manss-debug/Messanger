package com.example.yetanotherchat.repository;

import com.example.yetanotherchat.domain.GroupChat;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupChatRepository extends JpaRepository<GroupChat, Long> {

    List<GroupChat> findTop20ByNameContainingIgnoreCaseOrderByNameAsc(String name);
}

