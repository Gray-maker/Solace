package com.mwus.dto;

import com.mwus.entity.*;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Admin views deliberately contain COUNTS and account data only: never journals or mood details. */
public final class AdminDtos {
    private AdminDtos() { }

    public record StatsResponse(long totalUsers, long totalMoodEntries, long totalJournalEntries,
                                long totalPosts, long totalResources, long openReports) { }

    public record AdminUserResponse(Long id, String fullName, String email, Role role, AccountStatus accountStatus,
                                    LocalDateTime createdAt) {
        public static AdminUserResponse from(User u) {
            return new AdminUserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(),
                    u.getAccountStatus(), u.getCreatedAt());
        }
    }

    public record StatusRequest(@NotNull(message = "Status is required") AccountStatus status) { }

    public record PostStatusRequest(@NotNull(message = "Status is required") PostStatus status) { }

    /** Moderators see the post's authoring user id so repeat abuse can be handled (disclosed in the privacy notice). */
    public record AdminPostResponse(Long id, Long authorUserId, String alias, String title, String content,
                                    PostStatus status, LocalDateTime createdAt) { }

    public record ReportResponse(Long id, Long postId, String postTitle, String postContent, PostStatus postStatus,
                                 String reason, ReportStatus status, LocalDateTime createdAt) { }

    /** HIDE_POST hides the reported post; DISMISS closes the report with no action. */
    public enum ReportAction { HIDE_POST, DISMISS }

    public record ResolveReportRequest(@NotNull(message = "Action is required") ReportAction action) { }
}
