package com.example.yetanotherchat.api;

import com.example.yetanotherchat.domain.PrivateChat;
import com.example.yetanotherchat.domain.PrivateMessage;
import com.example.yetanotherchat.service.PrivateChatService;
import java.util.List;
import java.util.stream.Collectors;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/private-chats")
public class PrivateChatController {

    private final PrivateChatService privateChatService;

    public PrivateChatController(PrivateChatService privateChatService) {
        this.privateChatService = privateChatService;
    }

    @GetMapping
    public List<ApiModels.PrivateChatResponse> listChats(@RequestParam("userId") Long userId) {
        return privateChatService.listChatsForUser(userId)
                .stream()
                .map(chat -> ApiModels.PrivateChatResponse.from(
                        chat,
                        userId,
                        privateChatService.getLatestMessage(chat.getId()).orElse(null)
                ))
                .collect(Collectors.toList());
    }

    @PostMapping
    public ApiModels.PrivateChatResponse startChat(@Valid @RequestBody ApiModels.CreatePrivateChatRequest request) {
        PrivateChat chat = privateChatService.startChat(request.getFirstUserId(), request.getSecondUserId());
        return ApiModels.PrivateChatResponse.from(chat, request.getFirstUserId(), null);
    }

    @GetMapping("/{chatId}/messages")
    public List<ApiModels.MessageResponse> getMessages(@PathVariable Long chatId) {
        return privateChatService.getMessages(chatId)
                .stream()
                .map(ApiModels.MessageResponse::from)
                .collect(Collectors.toList());
    }

    @PostMapping("/{chatId}/messages")
    public ApiModels.MessageResponse sendMessage(
            @PathVariable Long chatId,
            @Valid @RequestBody ApiModels.SendMessageRequest request
    ) {
        PrivateMessage message = privateChatService.sendMessage(chatId, request.getSenderId(), request.getContent());
        return ApiModels.MessageResponse.from(message);
    }
}
