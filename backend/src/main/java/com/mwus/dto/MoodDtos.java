package com.mwus.dto;

import com.mwus.entity.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class MoodDtos {
    private MoodDtos() { }

    /** recordedAt is optional; the server uses "now" when it is missing. */
    public record MoodRequest(
            @NotNull(message = "Please choose a mood") Mood mood,
            @Size(max = 1000, message = "Description must be at most 1000 characters") String description,
            LocalDateTime recordedAt) { }

    public record MoodResponse(Long id, Mood mood, String description, LocalDateTime recordedAt) {
        public static MoodResponse from(MoodEntry m) {
            return new MoodResponse(m.getId(), m.getMood(), m.getDescription(), m.getRecordedAt());
        }
    }
}
