package com.example.yetanotherchat.service;

import com.example.yetanotherchat.domain.PrivateChat;
import com.example.yetanotherchat.domain.PrivateMessage;
import com.example.yetanotherchat.domain.UserEntity;
import com.example.yetanotherchat.repository.PrivateChatRepository;
import com.example.yetanotherchat.repository.PrivateMessageRepository;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PrivateChatService {

    private final PrivateChatRepository privateChatRepository;
    private final PrivateMessageRepository privateMessageRepository;
    private final UserService userService;

    public PrivateChatService(
            PrivateChatRepository privateChatRepository,
            PrivateMessageRepository privateMessageRepository,
            UserService userService
    ) {
        this.privateChatRepository = privateChatRepository;
        this.privateMessageRepository = privateMessageRepository;
        this.userService = userService;
    }

    public PrivateChat startChat(Long firstUserId, Long secondUserId) {
        if (firstUserId == null || secondUserId == null) {
            throw new IllegalArgumentException("Both users are required");
        }
        if (firstUserId.equals(secondUserId)) {
            throw new IllegalArgumentException("Cannot create a private chat with yourself");
        }

        UserEntity firstUser = userService.getUser(firstUserId);
        UserEntity secondUser = userService.getUser(secondUserId);
        UserEntity participantOne = firstUser.getId() < secondUser.getId() ? firstUser : secondUser;
        UserEntity participantTwo = firstUser.getId() < secondUser.getId() ? secondUser : firstUser;

        return privateChatRepository.findByParticipantOneAndParticipantTwo(participantOne, participantTwo)
                .orElseGet(() -> privateChatRepository.save(new PrivateChat(participantOne, participantTwo)));
    }

    @Transactional(readOnly = true)
    public List<PrivateChat> listChatsForUser(Long userId) {
        userService.getUser(userId);
        return privateChatRepository.findByParticipantOneIdOrParticipantTwoIdOrderByCreatedAtDesc(userId, userId);
    }

    @Transactional(readOnly = true)
    public List<PrivateMessage> getMessages(Long chatId) {
        getChat(chatId);
        return privateMessageRepository.findByChatIdOrderBySentAtAsc(chatId);
    }

    @Transactional(readOnly = true)
    public Optional<PrivateMessage> getLatestMessage(Long chatId) {
        getChat(chatId);
        return privateMessageRepository.findTopByChatIdOrderBySentAtDescIdDesc(chatId);
    }

    public PrivateMessage sendMessage(Long chatId, Long senderId, String content) {
        PrivateChat chat = getChat(chatId);
        UserEntity sender = userService.getUser(senderId);
        String normalizedContent = normalizeRequired(content, "Message content is required");

        boolean isParticipant = sender.getId().equals(chat.getParticipantOne().getId())
                || sender.getId().equals(chat.getParticipantTwo().getId());

        if (!isParticipant) {
            throw new IllegalArgumentException("User is not a participant of this private chat");
        }

        return privateMessageRepository.save(new PrivateMessage(chat, sender, normalizedContent));
    }

    @Transactional(readOnly = true)
    public PrivateChat getChat(Long chatId) {
        return privateChatRepository.findById(chatId)
                .orElseThrow(() -> new NoSuchElementException("Private chat not found: " + chatId));
    }

    private String normalizeRequired(String value, String message) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }
}
