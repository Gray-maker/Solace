package com.mwus.service;

import static com.mwus.dto.AdminDtos.*;

import com.mwus.entity.*;
import com.mwus.exception.*;
import com.mwus.repository.*;
import com.mwus.security.TokenService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Administrator functions. By design there is NO method here that reads journal content or mood details:
 * admins only get counts, account data and reported community content.
 */
@Service
public class AdminService {

    private final UserRepository users;
    private final MoodEntryRepository moods;
    private final JournalEntryRepository journal;
    private final PeerPostRepository posts;
    private final WellnessResourceRepository resources;
    private final ContentReportRepository reports;
    private final TokenService tokens;

    public AdminService(UserRepository users, MoodEntryRepository moods, JournalEntryRepository journal,
                        PeerPostRepository posts, WellnessResourceRepository resources,
                        ContentReportRepository reports, TokenService tokens) {
        this.users = users;
        this.moods = moods;
        this.journal = journal;
        this.posts = posts;
        this.resources = resources;
        this.reports = reports;
        this.tokens = tokens;
    }

    public StatsResponse stats() {
        return new StatsResponse(users.count(), moods.count(), journal.count(), posts.count(), resources.count(),
                reports.findByStatusOrderByCreatedAtDesc(ReportStatus.OPEN).size());
    }

    public List<AdminUserResponse> listUsers() {
        return users.findAllByOrderByCreatedAtDesc().stream().map(AdminUserResponse::from).toList();
    }

    @Transactional
    public AdminUserResponse setUserStatus(Long adminId, Long userId, AccountStatus status) {
        if (adminId.equals(userId)) {
            throw new BadRequestException("You cannot change the status of your own account.");
        }
        User u = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        u.setAccountStatus(status);
        users.save(u);
        if (status == AccountStatus.SUSPENDED) tokens.revokeAllForUser(userId); // sign them out immediately
        return AdminUserResponse.from(u);
    }

    public List<AdminPostResponse> listPosts() {
        return posts.findAllByOrderByCreatedAtDesc().stream().map(this::toAdminPost).toList();
    }

    @Transactional
    public AdminPostResponse setPostStatus(Long postId, PostStatus status) {
        PeerPost p = posts.findById(postId).orElseThrow(() -> new ResourceNotFoundException("Post not found."));
        p.setStatus(status);
        return toAdminPost(posts.save(p));
    }

    public List<ReportResponse> listReports(ReportStatus status) {
        List<ContentReport> found = status == null
                ? reports.findAllByOrderByCreatedAtDesc()
                : reports.findByStatusOrderByCreatedAtDesc(status);
        return found.stream().map(this::toReport).toList();
    }

    @Transactional
    public ReportResponse resolve(Long reportId, ReportAction action) {
        ContentReport r = reports.findById(reportId).orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        if (action == ReportAction.HIDE_POST) {
            posts.findById(r.getReportedPostId()).ifPresent(p -> {
                p.setStatus(PostStatus.HIDDEN);
                posts.save(p);
            });
            r.setStatus(ReportStatus.ACTION_TAKEN);
        } else {
            r.setStatus(ReportStatus.DISMISSED);
        }
        return toReport(reports.save(r));
    }

    private AdminPostResponse toAdminPost(PeerPost p) {
        return new AdminPostResponse(p.getId(), p.getUserId(), p.getAnonymousAlias(), p.getTitle(), p.getContent(),
                p.getStatus(), p.getCreatedAt());
    }

    private ReportResponse toReport(ContentReport r) {
        PeerPost p = posts.findById(r.getReportedPostId()).orElse(null);
        return new ReportResponse(r.getId(), r.getReportedPostId(), p == null ? null : p.getTitle(),
                p == null ? null : p.getContent(), p == null ? null : p.getStatus(),
                r.getReason(), r.getStatus(), r.getCreatedAt());
    }
}
