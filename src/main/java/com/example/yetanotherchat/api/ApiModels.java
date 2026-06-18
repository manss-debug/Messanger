package com.example.yetanotherchat.api;

import com.example.yetanotherchat.domain.GroupChat;
import com.example.yetanotherchat.domain.GroupMessage;
import com.example.yetanotherchat.domain.PrivateChat;
import com.example.yetanotherchat.domain.PrivateMessage;
import com.example.yetanotherchat.domain.UserEntity;
import java.time.Instant;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public final class ApiModels {

    private ApiModels() {
    }

    public static class CreateUserRequest {

        @NotBlank
        private String username;

        @NotBlank
        private String displayName;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }
    }

    public static class UpdateUserProfileRequest {

        @NotBlank
        private String displayName;

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }
    }

    public static class CreatePrivateChatRequest {

        @NotNull
        private Long firstUserId;

        @NotNull
        private Long secondUserId;

        public Long getFirstUserId() {
            return firstUserId;
        }

        public void setFirstUserId(Long firstUserId) {
            this.firstUserId = firstUserId;
        }

        public Long getSecondUserId() {
            return secondUserId;
        }

        public void setSecondUserId(Long secondUserId) {
            this.secondUserId = secondUserId;
        }
    }

    public static class SendMessageRequest {

        @NotNull
        private Long senderId;

        @NotBlank
        private String content;

        public Long getSenderId() {
            return senderId;
        }

        public void setSenderId(Long senderId) {
            this.senderId = senderId;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }

    public static class CreateGroupRequest {

        @NotBlank
        private String name;

        @NotBlank
        private String description;

        @NotNull
        private Long ownerId;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public Long getOwnerId() {
            return ownerId;
        }

        public void setOwnerId(Long ownerId) {
            this.ownerId = ownerId;
        }
    }

    public static class MembershipRequest {

        @NotNull
        private Long userId;

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }
    }

    public static class AddGroupMemberRequest {

        @NotNull
        private Long ownerId;

        @NotNull
        private Long userId;

        public Long getOwnerId() {
            return ownerId;
        }

        public void setOwnerId(Long ownerId) {
            this.ownerId = ownerId;
        }

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }
    }

    public static class UserResponse {

        private final Long id;
        private final String username;
        private final String displayName;
        private final Instant createdAt;

        public UserResponse(Long id, String username, String displayName, Instant createdAt) {
            this.id = id;
            this.username = username;
            this.displayName = displayName;
            this.createdAt = createdAt;
        }

        public static UserResponse from(UserEntity user) {
            return new UserResponse(user.getId(), user.getUsername(), user.getDisplayName(), user.getCreatedAt());
        }

        public Long getId() {
            return id;
        }

        public String getUsername() {
            return username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }
    }

    public static class PrivateChatResponse {

        private final Long id;
        private final Long otherUserId;
        private final String otherUsername;
        private final String otherDisplayName;
        private final Instant createdAt;
        private final Long latestMessageId;
        private final String latestMessagePreview;
        private final String latestMessageSenderDisplayName;
        private final Instant latestMessageAt;

        public PrivateChatResponse(
                Long id,
                Long otherUserId,
                String otherUsername,
                String otherDisplayName,
                Instant createdAt,
                Long latestMessageId,
                String latestMessagePreview,
                String latestMessageSenderDisplayName,
                Instant latestMessageAt
        ) {
            this.id = id;
            this.otherUserId = otherUserId;
            this.otherUsername = otherUsername;
            this.otherDisplayName = otherDisplayName;
            this.createdAt = createdAt;
            this.latestMessageId = latestMessageId;
            this.latestMessagePreview = latestMessagePreview;
            this.latestMessageSenderDisplayName = latestMessageSenderDisplayName;
            this.latestMessageAt = latestMessageAt;
        }

        public static PrivateChatResponse from(PrivateChat chat, Long activeUserId, PrivateMessage latestMessage) {
            UserEntity otherUser = chat.getParticipantOne().getId().equals(activeUserId)
                    ? chat.getParticipantTwo()
                    : chat.getParticipantOne();
            return new PrivateChatResponse(
                    chat.getId(),
                    otherUser.getId(),
                    otherUser.getUsername(),
                    otherUser.getDisplayName(),
                    chat.getCreatedAt(),
                    latestMessage == null ? null : latestMessage.getId(),
                    latestMessage == null ? null : buildPreview(latestMessage.getContent()),
                    latestMessage == null ? null : latestMessage.getSender().getDisplayName(),
                    latestMessage == null ? null : latestMessage.getSentAt()
            );
        }

        public Long getId() {
            return id;
        }

        public Long getOtherUserId() {
            return otherUserId;
        }

        public String getOtherUsername() {
            return otherUsername;
        }

        public String getOtherDisplayName() {
            return otherDisplayName;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public Long getLatestMessageId() {
            return latestMessageId;
        }

        public String getLatestMessagePreview() {
            return latestMessagePreview;
        }

        public String getLatestMessageSenderDisplayName() {
            return latestMessageSenderDisplayName;
        }

        public Instant getLatestMessageAt() {
            return latestMessageAt;
        }
    }

    public static class MessageResponse {

        private final Long id;
        private final Long senderId;
        private final String senderUsername;
        private final String senderDisplayName;
        private final String content;
        private final Instant sentAt;

        public MessageResponse(
                Long id,
                Long senderId,
                String senderUsername,
                String senderDisplayName,
                String content,
                Instant sentAt
        ) {
            this.id = id;
            this.senderId = senderId;
            this.senderUsername = senderUsername;
            this.senderDisplayName = senderDisplayName;
            this.content = content;
            this.sentAt = sentAt;
        }

        public static MessageResponse from(PrivateMessage message) {
            return new MessageResponse(
                    message.getId(),
                    message.getSender().getId(),
                    message.getSender().getUsername(),
                    message.getSender().getDisplayName(),
                    message.getContent(),
                    message.getSentAt()
            );
        }

        public static MessageResponse from(GroupMessage message) {
            return new MessageResponse(
                    message.getId(),
                    message.getSender().getId(),
                    message.getSender().getUsername(),
                    message.getSender().getDisplayName(),
                    message.getContent(),
                    message.getSentAt()
            );
        }

        public Long getId() {
            return id;
        }

        public Long getSenderId() {
            return senderId;
        }

        public String getSenderUsername() {
            return senderUsername;
        }

        public String getSenderDisplayName() {
            return senderDisplayName;
        }

        public String getContent() {
            return content;
        }

        public Instant getSentAt() {
            return sentAt;
        }
    }

    public static class GroupResponse {

        private final Long id;
        private final String name;
        private final String description;
        private final long memberCount;
        private final boolean joined;
        private final Long ownerId;
        private final String ownerDisplayName;
        private final boolean ownedByCurrentUser;
        private final Instant createdAt;
        private final Long latestMessageId;
        private final String latestMessagePreview;
        private final String latestMessageSenderDisplayName;
        private final Instant latestMessageAt;

        public GroupResponse(
                Long id,
                String name,
                String description,
                long memberCount,
                boolean joined,
                Long ownerId,
                String ownerDisplayName,
                boolean ownedByCurrentUser,
                Instant createdAt,
                Long latestMessageId,
                String latestMessagePreview,
                String latestMessageSenderDisplayName,
                Instant latestMessageAt
        ) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.memberCount = memberCount;
            this.joined = joined;
            this.ownerId = ownerId;
            this.ownerDisplayName = ownerDisplayName;
            this.ownedByCurrentUser = ownedByCurrentUser;
            this.createdAt = createdAt;
            this.latestMessageId = latestMessageId;
            this.latestMessagePreview = latestMessagePreview;
            this.latestMessageSenderDisplayName = latestMessageSenderDisplayName;
            this.latestMessageAt = latestMessageAt;
        }

        public static GroupResponse from(
                GroupChat groupChat,
                long memberCount,
                boolean joined,
                boolean ownedByCurrentUser,
                GroupMessage latestMessage
        ) {
            return new GroupResponse(
                    groupChat.getId(),
                    groupChat.getName(),
                    groupChat.getDescription(),
                    memberCount,
                    joined,
                    groupChat.getCreatedBy().getId(),
                    groupChat.getCreatedBy().getDisplayName(),
                    ownedByCurrentUser,
                    groupChat.getCreatedAt(),
                    latestMessage == null ? null : latestMessage.getId(),
                    latestMessage == null ? null : buildPreview(latestMessage.getContent()),
                    latestMessage == null ? null : latestMessage.getSender().getDisplayName(),
                    latestMessage == null ? null : latestMessage.getSentAt()
            );
        }

        public Long getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public long getMemberCount() {
            return memberCount;
        }

        public boolean isJoined() {
            return joined;
        }

        public Long getOwnerId() {
            return ownerId;
        }

        public String getOwnerDisplayName() {
            return ownerDisplayName;
        }

        public boolean isOwnedByCurrentUser() {
            return ownedByCurrentUser;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public Long getLatestMessageId() {
            return latestMessageId;
        }

        public String getLatestMessagePreview() {
            return latestMessagePreview;
        }

        public String getLatestMessageSenderDisplayName() {
            return latestMessageSenderDisplayName;
        }

        public Instant getLatestMessageAt() {
            return latestMessageAt;
        }
    }

    public static class GroupMemberResponse {

        private final Long id;
        private final String username;
        private final String displayName;
        private final boolean owner;
        private final Instant joinedAt;

        public GroupMemberResponse(Long id, String username, String displayName, boolean owner, Instant joinedAt) {
            this.id = id;
            this.username = username;
            this.displayName = displayName;
            this.owner = owner;
            this.joinedAt = joinedAt;
        }

        public static GroupMemberResponse from(UserEntity user, boolean owner, Instant joinedAt) {
            return new GroupMemberResponse(user.getId(), user.getUsername(), user.getDisplayName(), owner, joinedAt);
        }

        public Long getId() {
            return id;
        }

        public String getUsername() {
            return username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isOwner() {
            return owner;
        }

        public Instant getJoinedAt() {
            return joinedAt;
        }
    }

    public static class ErrorResponse {

        private final String message;

        public ErrorResponse(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }
    }

    private static String buildPreview(String content) {
        if (content == null) {
            return null;
        }
        String normalized = content.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= 72) {
            return normalized;
        }
        return normalized.substring(0, 69) + "...";
    }
}
