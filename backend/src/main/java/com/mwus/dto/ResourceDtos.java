package com.mwus.dto;

import com.mwus.entity.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class ResourceDtos {
    private ResourceDtos() { }

    public record ResourceRequest(
            @NotBlank(message = "Title is required") @Size(max = 150, message = "Title must be at most 150 characters") String title,
            @NotNull(message = "Category is required") ResourceCategory category,
            @NotBlank(message = "Description is required") @Size(max = 500, message = "Description must be at most 500 characters") String description,
            @NotBlank(message = "Content is required") @Size(max = 10000, message = "Content is too long") String content) { }

    public record ResourceResponse(Long id, String title, ResourceCategory category, String description,
                                   String content, LocalDateTime createdAt, LocalDateTime updatedAt) {
        public static ResourceResponse from(WellnessResource r) {
            return new ResourceResponse(r.getId(), r.getTitle(), r.getCategory(), r.getDescription(),
                    r.getContent(), r.getCreatedAt(), r.getUpdatedAt());
        }
    }
}
