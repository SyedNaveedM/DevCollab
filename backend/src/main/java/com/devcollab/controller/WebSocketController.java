package com.devcollab.controller;

import com.devcollab.service.AuthService;
import com.devcollab.service.UserService;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.LocalDateTime;

@Controller
@RequiredArgsConstructor
public class WebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final UserService userService;

    @MessageMapping("/project/{projectId}/chat")
    public void handleChatMessage(@DestinationVariable Long projectId,
                                   @Payload ChatMessage message,
                                   Principal principal) {
        if (principal != null) {
            var user = userService.getUserEntityByEmail(principal.getName());
            ChatMessage outgoing = ChatMessage.builder()
                    .type(ChatMessage.MessageType.CHAT)
                    .content(message.getContent())
                    .senderId(user.getId())
                    .senderName(user.getName())
                    .senderAvatar(user.getAvatarUrl())
                    .projectId(projectId)
                    .timestamp(LocalDateTime.now())
                    .build();

            messagingTemplate.convertAndSend("/topic/projects/" + projectId, outgoing);
        }
    }

    @MessageMapping("/project/{projectId}/join")
    public void handleJoin(@DestinationVariable Long projectId, Principal principal) {
        if (principal != null) {
            var user = userService.getUserEntityByEmail(principal.getName());
            ChatMessage joinMessage = ChatMessage.builder()
                    .type(ChatMessage.MessageType.JOIN)
                    .content(user.getName() + " joined the project")
                    .senderId(user.getId())
                    .senderName(user.getName())
                    .projectId(projectId)
                    .timestamp(LocalDateTime.now())
                    .build();

            messagingTemplate.convertAndSend("/topic/projects/" + projectId, joinMessage);
        }
    }

    @Data
    @Builder
    public static class ChatMessage {
        private MessageType type;
        private String content;
        private Long senderId;
        private String senderName;
        private String senderAvatar;
        private Long projectId;
        private LocalDateTime timestamp;

        public enum MessageType {
            CHAT, JOIN, LEAVE, TYPING
        }
    }
}
