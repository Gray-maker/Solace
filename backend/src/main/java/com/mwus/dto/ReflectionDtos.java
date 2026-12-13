package com.mwus.dto;

import com.mwus.entity.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class ReflectionDtos {
    private ReflectionDtos() { }

    public record ReflectionRequest(
            @NotBlank(message = "Please write something to reflect on") @Size(max = 5000, message = "Text is too long") String userResponse,
            @Size(max = 500, message = "Prompt is too long") String prompt) { }

    public record ReflectionResponse(Long id, String prompt, String userResponse, String assistantResponse,
                                     boolean supportAlert, ResourceCategory suggestedCategory, LocalDateTime createdAt) { }

    public record HistoryItem(Long id, String prompt, String userResponse, String assistantResponse, LocalDateTime createdAt) {
        public static HistoryItem from(ReflectionSession s) {
            return new HistoryItem(s.getId(), s.getPrompt(), s.getUserResponse(), s.getAssistantResponse(), s.getCreatedAt());
        }
    }
}
