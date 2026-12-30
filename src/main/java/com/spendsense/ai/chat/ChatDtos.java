package com.spendsense.ai.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {}

    public record ChatRequest(
            UUID sessionId,

            @NotBlank(message = "Message cannot be empty")
            @Size(max = 1000, message = "Message must be at most 1000 characters")
            String message
    ) {}

    public record ChatSessionResponse(
            UUID id,
            String title,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static ChatSessionResponse from(ChatSession s) {
            return new ChatSessionResponse(s.getId(), s.getTitle(), s.getCreatedAt(), s.getUpdatedAt());
        }
    }

    public record ChatMessageResponse(
            Long id,
            String role,
            String content,
            List<String> toolsUsed,
            Instant createdAt
    ) {}
}
