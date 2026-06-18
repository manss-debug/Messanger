package com.example.yetanotherchat.config;

import com.example.yetanotherchat.domain.GroupChat;
import com.example.yetanotherchat.domain.PrivateChat;
import com.example.yetanotherchat.domain.UserEntity;
import com.example.yetanotherchat.service.GroupChatService;
import com.example.yetanotherchat.service.PrivateChatService;
import com.example.yetanotherchat.service.UserService;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
public class DemoDataInitializer {

    @Bean
    CommandLineRunner seedDemoData(
            UserService userService,
            PrivateChatService privateChatService,
            GroupChatService groupChatService
    ) {
        return args -> {
            List<UserEntity> existingUsers = userService.searchUsers("");
            if (!existingUsers.isEmpty()) {
                return;
            }

            UserEntity alice = userService.createUser("alice", "Alice");
            UserEntity bob = userService.createUser("bob", "Bob");
            UserEntity charlie = userService.createUser("charlie", "Charlie");

            PrivateChat privateChat = privateChatService.startChat(alice.getId(), bob.getId());
            privateChatService.sendMessage(privateChat.getId(), alice.getId(), "Привет, Bob!");
            privateChatService.sendMessage(privateChat.getId(), bob.getId(), "Привет! Готов к демо.");

            GroupChat groupChat = groupChatService.createGroup(
                    "java-team",
                    "Группа для обсуждения учебного мессенджера",
                    alice.getId()
            );
            groupChatService.joinGroup(groupChat.getId(), bob.getId());
            groupChatService.joinGroup(groupChat.getId(), charlie.getId());
            groupChatService.sendMessage(groupChat.getId(), alice.getId(), "Добро пожаловать в общий чат.");
            groupChatService.sendMessage(groupChat.getId(), charlie.getId(), "История сообщений уже хранится в БД.");
        };
    }
}

