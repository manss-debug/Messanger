package com.example.yetanotherchat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.yetanotherchat.domain.PrivateChat;
import com.example.yetanotherchat.domain.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PrivateChatServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private PrivateChatService privateChatService;

    @Test
    void startChatReturnsSameChatRegardlessOfUserOrder() {
        UserEntity alice = userService.createUser("alice_test", "Alice Test");
        UserEntity bob = userService.createUser("bob_test", "Bob Test");

        PrivateChat first = privateChatService.startChat(alice.getId(), bob.getId());
        PrivateChat second = privateChatService.startChat(bob.getId(), alice.getId());

        assertThat(first.getId()).isEqualTo(second.getId());
    }

    @Test
    void outsiderCannotSendMessageToPrivateChat() {
        UserEntity alice = userService.createUser("alice_guard", "Alice Guard");
        UserEntity bob = userService.createUser("bob_guard", "Bob Guard");
        UserEntity eve = userService.createUser("eve_guard", "Eve Guard");

        PrivateChat chat = privateChatService.startChat(alice.getId(), bob.getId());

        assertThatThrownBy(() -> privateChatService.sendMessage(chat.getId(), eve.getId(), "hack"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a participant");
    }
}

