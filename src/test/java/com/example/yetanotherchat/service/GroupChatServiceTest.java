package com.example.yetanotherchat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.yetanotherchat.domain.GroupChat;
import com.example.yetanotherchat.domain.UserEntity;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class GroupChatServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private GroupChatService groupChatService;

    @Test
    void creatorIsAddedToGroupAndCanInviteOthers() {
        UserEntity owner = userService.createUser("owner_group", "Owner Group");
        UserEntity member = userService.createUser("member_group", "Member Group");

        GroupChat group = groupChatService.createGroup("Study room", "Java practice", owner.getId());
        groupChatService.joinGroup(group.getId(), member.getId());

        assertThat(groupChatService.countMembers(group.getId())).isEqualTo(2);
        assertThat(groupChatService.isMember(group.getId(), owner.getId())).isTrue();
        assertThat(groupChatService.isMember(group.getId(), member.getId())).isTrue();
    }

    @Test
    void userMustJoinBeforePostingToGroup() {
        UserEntity owner = userService.createUser("owner_guard", "Owner Guard");
        UserEntity outsider = userService.createUser("outsider_guard", "Outsider Guard");

        GroupChat group = groupChatService.createGroup("Backend", "Group for backend", owner.getId());

        assertThatThrownBy(() -> groupChatService.sendMessage(group.getId(), outsider.getId(), "hello"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("join the group");
    }

    @Test
    void ownerCanAddMembersButRegularMemberCannot() {
        UserEntity owner = userService.createUser("owner_adds", "Owner Adds");
        UserEntity member = userService.createUser("member_adds", "Member Adds");
        UserEntity target = userService.createUser("target_adds", "Target Adds");

        GroupChat group = groupChatService.createGroup("Team chat", "Owner-managed room", owner.getId());
        groupChatService.addMemberAsOwner(group.getId(), owner.getId(), member.getId());

        assertThat(groupChatService.isMember(group.getId(), member.getId())).isTrue();

        assertThatThrownBy(() -> groupChatService.addMemberAsOwner(group.getId(), member.getId(), target.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only the group owner");
    }

    @Test
    void ownerCanRemoveMemberButRegularMemberCannot() {
        UserEntity owner = userService.createUser("owner_remove", "Owner Remove");
        UserEntity member = userService.createUser("member_remove", "Member Remove");
        UserEntity outsider = userService.createUser("outsider_remove", "Outsider Remove");

        GroupChat group = groupChatService.createGroup("Ops room", "Group moderation", owner.getId());
        groupChatService.joinGroup(group.getId(), member.getId());
        groupChatService.joinGroup(group.getId(), outsider.getId());

        groupChatService.removeMember(group.getId(), owner.getId(), member.getId());

        assertThat(groupChatService.isMember(group.getId(), member.getId())).isFalse();

        assertThatThrownBy(() -> groupChatService.removeMember(group.getId(), outsider.getId(), member.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only the group owner");
    }

    @Test
    void ownerCanLeaveAndOwnershipMovesToNextMember() {
        UserEntity owner = userService.createUser("owner_leave", "Owner Leave");
        UserEntity nextOwner = userService.createUser("next_owner_leave", "Next Owner");
        UserEntity member = userService.createUser("member_leave", "Member Leave");

        GroupChat group = groupChatService.createGroup("Transfer room", "Owner handoff", owner.getId());
        groupChatService.joinGroup(group.getId(), nextOwner.getId());
        groupChatService.joinGroup(group.getId(), member.getId());

        groupChatService.leaveGroup(group.getId(), owner.getId());

        assertThat(groupChatService.isMember(group.getId(), owner.getId())).isFalse();
        assertThat(groupChatService.getGroup(group.getId()).getCreatedBy().getId()).isEqualTo(nextOwner.getId());
        assertThat(groupChatService.isOwner(group.getId(), nextOwner.getId())).isTrue();
    }

    @Test
    void ownerLeavingLastMemberDeletesGroup() {
        UserEntity owner = userService.createUser("owner_last_leave", "Owner Last Leave");
        GroupChat group = groupChatService.createGroup("Solo room", "Single owner room", owner.getId());

        groupChatService.leaveGroup(group.getId(), owner.getId());

        assertThatThrownBy(() -> groupChatService.getGroup(group.getId()))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("Group not found");
    }

    @Test
    void ownerCanDeleteGroupButRegularMemberCannot() {
        UserEntity owner = userService.createUser("owner_delete", "Owner Delete");
        UserEntity member = userService.createUser("member_delete", "Member Delete");
        GroupChat group = groupChatService.createGroup("Delete room", "Disposable room", owner.getId());
        groupChatService.joinGroup(group.getId(), member.getId());

        assertThatThrownBy(() -> groupChatService.deleteGroup(group.getId(), member.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only the group owner");

        groupChatService.deleteGroup(group.getId(), owner.getId());

        assertThatThrownBy(() -> groupChatService.getGroup(group.getId()))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("Group not found");
    }
}
