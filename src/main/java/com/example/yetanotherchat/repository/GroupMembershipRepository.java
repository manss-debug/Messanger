package com.example.yetanotherchat.repository;

import com.example.yetanotherchat.domain.GroupMembership;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMembershipRepository extends JpaRepository<GroupMembership, Long> {

    List<GroupMembership> findByGroupChatId(Long groupChatId);

    List<GroupMembership> findByGroupChatIdOrderByJoinedAtAscIdAsc(Long groupChatId);

    Optional<GroupMembership> findByGroupChatIdAndUserId(Long groupChatId, Long userId);

    List<GroupMembership> findByUserIdOrderByJoinedAtDesc(Long userId);

    long countByGroupChatId(Long groupChatId);

    boolean existsByGroupChatIdAndUserId(Long groupChatId, Long userId);

    void deleteByGroupChatId(Long groupChatId);
}
