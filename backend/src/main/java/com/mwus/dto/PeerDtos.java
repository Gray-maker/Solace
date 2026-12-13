package com.mwus.dto;

import com.mwus.entity.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

/** Note: none of these responses contain a real name, email or user id of the author. */
public final class PeerDtos {
    private PeerDtos() { }

    public record PostRequest(
            @NotBlank(message = "Title is required") @Size(max = 150, message = "Title must be at most 150 characters") String title,
            @NotBlank(message = "Content is required") @Size(max = 5000, message = "Content must be at most 5000 characters") String content) { }

    public record ReplyRequest(
            @NotBlank(message = "Reply cannot be empty") @Size(max = 2000, message = "Reply must be at most 2000 characters") String content) { }

    public record ReportRequest(
            @NotBlank(message = "Please tell us why you are reporting this") @Size(min = 5, max = 500, message = "Reason must be 5-500 characters") String reason) { }

    public record ReplyResponse(Long id, String alias, String content, LocalDateTime createdAt, boolean mine) { }

    public record PostResponse(Long id, String alias, String title, String content, LocalDateTime createdAt,
                               long replyCount, boolean mine, List<ReplyResponse> replies) { }
}
