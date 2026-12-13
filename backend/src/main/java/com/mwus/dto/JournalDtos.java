package com.mwus.dto;

import com.mwus.entity.JournalEntry;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class JournalDtos {
    private JournalDtos() { }

    public record JournalRequest(
            @NotBlank(message = "Title is required") @Size(max = 150, message = "Title must be at most 150 characters") String title,
            @NotBlank(message = "Content is required") @Size(max = 10000, message = "Content is too long") String content) { }

    public record JournalResponse(Long id, String title, String content, LocalDateTime createdAt, LocalDateTime updatedAt) {
        public static JournalResponse from(JournalEntry j) {
            return new JournalResponse(j.getId(), j.getTitle(), j.getContent(), j.getCreatedAt(), j.getUpdatedAt());
        }
    }
}
