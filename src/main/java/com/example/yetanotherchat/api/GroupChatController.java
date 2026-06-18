package com.example.yetanotherchat.api;

import com.example.yetanotherchat.domain.GroupChat;
import com.example.yetanotherchat.domain.GroupMembership;
import com.example.yetanotherchat.domain.GroupMessage;
import com.example.yetanotherchat.service.GroupChatService;
import java.util.List;
import java.util.stream.Collectors;
import javax.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class GroupChatController {

    private final GroupChatService groupChatService;

    public GroupChatController(GroupChatService groupChatService) {
        this.groupChatService = groupChatService;
    }

    @GetMapping("/groups")
    public List<ApiModels.GroupResponse> searchGroups(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "userId", required = false) Long userId
    ) {
        return groupChatService.searchGroups(query)
                .stream()
                .map(group -> mapGroup(group, userId))
                .collect(Collectors.toList());
    }

    @GetMapping("/users/{userId}/groups")
    public List<ApiModels.GroupResponse> listGroupsForUser(@PathVariable Long userId) {
        return groupChatService.listGroupsForUser(userId)
                .stream()
                .map(group -> mapGroup(group, userId))
                .collect(Collectors.toList());
    }

    @PostMapping("/groups")
    public ApiModels.GroupResponse createGroup(@Valid @RequestBody ApiModels.CreateGroupRequest request) {
        GroupChat groupChat = groupChatService.createGroup(request.getName(), request.getDescription(), request.getOwnerId());
        return mapGroup(groupChat, request.getOwnerId());
    }

    @DeleteMapping("/groups/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(
            @PathVariable Long groupId,
            @RequestParam("actorId") Long actorId
    ) {
        groupChatService.deleteGroup(groupId, actorId);
    }

    @PostMapping("/groups/{groupId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void joinGroup(@PathVariable Long groupId, @Valid @RequestBody ApiModels.MembershipRequest request) {
        groupChatService.joinGroup(groupId, request.getUserId());
    }

    @PostMapping("/groups/{groupId}/members/add")
    public ApiModels.GroupResponse addMember(
            @PathVariable Long groupId,
            @Valid @RequestBody ApiModels.AddGroupMemberRequest request
    ) {
        groupChatService.addMemberAsOwner(groupId, request.getOwnerId(), request.getUserId());
        GroupChat groupChat = groupChatService.getGroup(groupId);
        return mapGroup(groupChat, request.getOwnerId());
    }

    @DeleteMapping("/groups/{groupId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveGroup(
            @PathVariable Long groupId,
            @PathVariable Long userId,
            @RequestParam(value = "actorId", required = false) Long actorId
    ) {
        groupChatService.removeMember(groupId, actorId == null ? userId : actorId, userId);
    }

    @GetMapping("/groups/{groupId}/members")
    public List<ApiModels.GroupMemberResponse> getMembers(@PathVariable Long groupId) {
        GroupChat groupChat = groupChatService.getGroup(groupId);
        return groupChatService.listMembers(groupId)
                .stream()
                .map(membership -> mapMember(groupChat, membership))
                .collect(Collectors.toList());
    }

    @GetMapping("/groups/{groupId}/messages")
    public List<ApiModels.MessageResponse> getMessages(@PathVariable Long groupId) {
        return groupChatService.getMessages(groupId)
                .stream()
                .map(ApiModels.MessageResponse::from)
                .collect(Collectors.toList());
    }

    @PostMapping("/groups/{groupId}/messages")
    public ApiModels.MessageResponse sendMessage(
            @PathVariable Long groupId,
            @Valid @RequestBody ApiModels.SendMessageRequest request
    ) {
        GroupMessage message = groupChatService.sendMessage(groupId, request.getSenderId(), request.getContent());
        return ApiModels.MessageResponse.from(message);
    }

    private ApiModels.GroupResponse mapGroup(GroupChat groupChat, Long userId) {
        return ApiModels.GroupResponse.from(
                groupChat,
                groupChatService.countMembers(groupChat.getId()),
                groupChatService.isMember(groupChat.getId(), userId),
                groupChatService.isOwner(groupChat.getId(), userId),
                groupChatService.getLatestMessage(groupChat.getId()).orElse(null)
        );
    }

    private ApiModels.GroupMemberResponse mapMember(GroupChat groupChat, GroupMembership membership) {
        return ApiModels.GroupMemberResponse.from(
                membership.getUser(),
                membership.getUser().getId().equals(groupChat.getCreatedBy().getId()),
                membership.getJoinedAt()
        );
    }
}
