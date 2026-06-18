package com.example.yetanotherchat.service;

import com.example.yetanotherchat.domain.GroupChat;
import com.example.yetanotherchat.domain.GroupMembership;
import com.example.yetanotherchat.domain.GroupMessage;
import com.example.yetanotherchat.domain.UserEntity;
import com.example.yetanotherchat.repository.GroupChatRepository;
import com.example.yetanotherchat.repository.GroupMembershipRepository;
import com.example.yetanotherchat.repository.GroupMessageRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GroupChatService {

    private final GroupChatRepository groupChatRepository;
    private final GroupMembershipRepository groupMembershipRepository;
    private final GroupMessageRepository groupMessageRepository;
    private final UserService userService;

    public GroupChatService(
            GroupChatRepository groupChatRepository,
            GroupMembershipRepository groupMembershipRepository,
            GroupMessageRepository groupMessageRepository,
            UserService userService
    ) {
        this.groupChatRepository = groupChatRepository;
        this.groupMembershipRepository = groupMembershipRepository;
        this.groupMessageRepository = groupMessageRepository;
        this.userService = userService;
    }

    public GroupChat createGroup(String name, String description, Long ownerId) {
        String normalizedName = normalizeRequired(name, "Group name is required");
        String normalizedDescription = normalizeRequired(description, "Group description is required");
        UserEntity owner = userService.getUser(ownerId);

        GroupChat groupChat = groupChatRepository.save(new GroupChat(normalizedName, normalizedDescription, owner));
        groupMembershipRepository.save(new GroupMembership(groupChat, owner));
        return groupChat;
    }

    @Transactional(readOnly = true)
    public List<GroupChat> searchGroups(String query) {
        String normalized = query == null ? "" : query.trim();
        return groupChatRepository.findTop20ByNameContainingIgnoreCaseOrderByNameAsc(normalized);
    }

    @Transactional(readOnly = true)
    public List<GroupChat> listGroupsForUser(Long userId) {
        userService.getUser(userId);
        List<GroupMembership> memberships = groupMembershipRepository.findByUserIdOrderByJoinedAtDesc(userId);
        List<GroupChat> groups = new ArrayList<GroupChat>();
        for (GroupMembership membership : memberships) {
            groups.add(membership.getGroupChat());
        }
        return groups;
    }

    public void joinGroup(Long groupId, Long userId) {
        GroupChat groupChat = getGroup(groupId);
        UserEntity user = userService.getUser(userId);
        addMembershipIfMissing(groupChat, user);
    }

    public void addMemberAsOwner(Long groupId, Long ownerId, Long targetUserId) {
        GroupChat groupChat = getGroup(groupId);
        if (!groupChat.getCreatedBy().getId().equals(ownerId)) {
            throw new IllegalArgumentException("Only the group owner can add members");
        }

        UserEntity user = userService.getUser(targetUserId);
        addMembershipIfMissing(groupChat, user);
    }

    public void leaveGroup(Long groupId, Long userId) {
        removeMember(groupId, userId, userId);
    }

    public void deleteGroup(Long groupId, Long actorId) {
        GroupChat groupChat = getGroup(groupId);
        if (actorId == null || !groupChat.getCreatedBy().getId().equals(actorId)) {
            throw new IllegalArgumentException("Only the group owner can delete the group");
        }

        groupMessageRepository.deleteByGroupChatId(groupId);
        groupMembershipRepository.deleteByGroupChatId(groupId);
        groupChatRepository.delete(groupChat);
    }

    public void removeMember(Long groupId, Long actorId, Long targetUserId) {
        GroupChat groupChat = getGroup(groupId);
        if (actorId == null || targetUserId == null) {
            throw new IllegalArgumentException("Actor and target user are required");
        }
        if (groupChat.getCreatedBy().getId().equals(targetUserId)) {
            if (!actorId.equals(targetUserId)) {
                throw new IllegalArgumentException("Only the group owner can manage owner removal");
            }
            handleOwnerExit(groupChat, targetUserId);
            return;
        }
        if (!actorId.equals(targetUserId) && !groupChat.getCreatedBy().getId().equals(actorId)) {
            throw new IllegalArgumentException("Only the group owner can remove other members");
        }

        GroupMembership membership = groupMembershipRepository.findByGroupChatIdAndUserId(groupId, targetUserId)
                .orElseThrow(() -> new NoSuchElementException("Membership not found"));
        groupMembershipRepository.delete(membership);
    }

    public GroupMessage sendMessage(Long groupId, Long senderId, String content) {
        if (!groupMembershipRepository.existsByGroupChatIdAndUserId(groupId, senderId)) {
            throw new IllegalArgumentException("User must join the group before sending messages");
        }

        GroupChat groupChat = getGroup(groupId);
        UserEntity sender = userService.getUser(senderId);
        String normalizedContent = normalizeRequired(content, "Message content is required");

        return groupMessageRepository.save(new GroupMessage(groupChat, sender, normalizedContent));
    }

    @Transactional(readOnly = true)
    public List<GroupMessage> getMessages(Long groupId) {
        getGroup(groupId);
        return groupMessageRepository.findByGroupChatIdOrderBySentAtAsc(groupId);
    }

    @Transactional(readOnly = true)
    public Optional<GroupMessage> getLatestMessage(Long groupId) {
        getGroup(groupId);
        return groupMessageRepository.findTopByGroupChatIdOrderBySentAtDescIdDesc(groupId);
    }

    @Transactional(readOnly = true)
    public GroupChat getGroup(Long groupId) {
        return groupChatRepository.findById(groupId)
                .orElseThrow(() -> new NoSuchElementException("Group not found: " + groupId));
    }

    @Transactional(readOnly = true)
    public List<GroupMembership> listMembers(Long groupId) {
        GroupChat groupChat = getGroup(groupId);
        List<GroupMembership> memberships = new ArrayList<GroupMembership>(groupMembershipRepository.findByGroupChatId(groupId));
        memberships.sort(
                Comparator
                        .comparing((GroupMembership membership) -> !membership.getUser().getId().equals(groupChat.getCreatedBy().getId()))
                        .thenComparing(membership -> membership.getUser().getDisplayName().toLowerCase(Locale.ROOT))
        );
        return memberships;
    }

    @Transactional(readOnly = true)
    public long countMembers(Long groupId) {
        return groupMembershipRepository.countByGroupChatId(groupId);
    }

    @Transactional(readOnly = true)
    public boolean isMember(Long groupId, Long userId) {
        if (userId == null) {
            return false;
        }
        return groupMembershipRepository.existsByGroupChatIdAndUserId(groupId, userId);
    }

    @Transactional(readOnly = true)
    public boolean isOwner(Long groupId, Long userId) {
        if (userId == null) {
            return false;
        }
        return getGroup(groupId).getCreatedBy().getId().equals(userId);
    }

    private void addMembershipIfMissing(GroupChat groupChat, UserEntity user) {
        if (groupMembershipRepository.existsByGroupChatIdAndUserId(groupChat.getId(), user.getId())) {
            return;
        }
        groupMembershipRepository.save(new GroupMembership(groupChat, user));
    }

    private void handleOwnerExit(GroupChat groupChat, Long ownerId) {
        GroupMembership ownerMembership = groupMembershipRepository.findByGroupChatIdAndUserId(groupChat.getId(), ownerId)
                .orElseThrow(() -> new NoSuchElementException("Membership not found"));

        List<GroupMembership> memberships = groupMembershipRepository.findByGroupChatIdOrderByJoinedAtAscIdAsc(groupChat.getId());
        GroupMembership nextOwnerMembership = null;
        for (GroupMembership membership : memberships) {
            if (!membership.getUser().getId().equals(ownerId)) {
                nextOwnerMembership = membership;
                break;
            }
        }

        if (nextOwnerMembership == null) {
            deleteGroup(groupChat.getId(), ownerId);
            return;
        }

        groupMembershipRepository.delete(ownerMembership);
        groupChat.setCreatedBy(nextOwnerMembership.getUser());
        groupChatRepository.save(groupChat);
    }

    private String normalizeRequired(String value, String message) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }
}
