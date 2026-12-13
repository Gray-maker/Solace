package com.mwus.service;

import static com.mwus.dto.PeerDtos.*;

import com.mwus.entity.*;
import com.mwus.exception.*;
import com.mwus.repository.*;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Anonymous peer support. Posts show only the author's alias. The real user id is still stored so
 * moderators can act on abuse: this is pseudonymity, NOT complete anonymity.
 */
@Service
public class PeerService {

    /** Tiny placeholder filter. A real deployment needs a proper moderation policy and tooling. */
    private static final List<Pattern> BLOCKED_TERMS = List.of(
            Pattern.compile("\\bkill yourself\\b"), Pattern.compile("\\bkys\\b"), Pattern.compile("\\byou should die\\b"));

    private final PeerPostRepository posts;
    private final PeerReplyRepository replies;
    private final ContentReportRepository reports;
    private final UserRepository users;

    public PeerService(PeerPostRepository posts, PeerReplyRepository replies,
                       ContentReportRepository reports, UserRepository users) {
        this.posts = posts;
        this.replies = replies;
        this.reports = reports;
        this.users = users;
    }

    public List<PostResponse> list(Long viewerId) {
        return posts.findByStatusOrderByCreatedAtDesc(PostStatus.ACTIVE).stream()
                .map(p -> toResponse(p, viewerId, false)).toList();
    }

    public PostResponse get(Long viewerId, Long postId) {
        return toResponse(visiblePost(postId), viewerId, true);
    }

    @Transactional
    public PostResponse createPost(Long userId, PostRequest req) {
        checkContent(req.title());
        checkContent(req.content());
        User u = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        PeerPost p = new PeerPost();
        p.setUserId(userId);
        p.setAnonymousAlias(u.getAnonymousAlias());
        p.setTitle(req.title().trim());
        p.setContent(req.content().trim());
        p.setStatus(PostStatus.ACTIVE);
        return toResponse(posts.save(p), userId, true);
    }

    @Transactional
    public ReplyResponse reply(Long userId, Long postId, ReplyRequest req) {
        visiblePost(postId);
        checkContent(req.content());
        User u = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        PeerReply r = new PeerReply();
        r.setPostId(postId);
        r.setUserId(userId);
        r.setAnonymousAlias(u.getAnonymousAlias());
        r.setContent(req.content().trim());
        return toReply(replies.save(r), userId);
    }

    @Transactional
    public void report(Long reporterId, Long postId, ReportRequest req) {
        visiblePost(postId);
        if (reports.existsByReporterUserIdAndReportedPostId(reporterId, postId)) {
            throw new ConflictException("You have already reported this post.");
        }
        ContentReport c = new ContentReport();
        c.setReporterUserId(reporterId);
        c.setReportedPostId(postId);
        c.setReason(req.reason().trim());
        c.setStatus(ReportStatus.OPEN);
        reports.save(c);
    }

    // ----- helpers -----

    private PeerPost visiblePost(Long id) {
        PeerPost p = posts.findById(id).orElseThrow(() -> new ResourceNotFoundException("Post not found."));
        if (p.getStatus() != PostStatus.ACTIVE) throw new ResourceNotFoundException("Post not found.");
        return p;
    }

    private void checkContent(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (Pattern bad : BLOCKED_TERMS) {
            if (bad.matcher(lower).find()) {
                throw new BadRequestException("This text doesn't meet our community guidelines. Please be kind and supportive.");
            }
        }
    }

    private PostResponse toResponse(PeerPost p, Long viewerId, boolean withReplies) {
        List<ReplyResponse> rs = withReplies
                ? replies.findByPostIdOrderByCreatedAtAsc(p.getId()).stream().map(r -> toReply(r, viewerId)).toList()
                : List.of();
        long count = withReplies ? rs.size() : replies.countByPostId(p.getId());
        return new PostResponse(p.getId(), p.getAnonymousAlias(), p.getTitle(), p.getContent(), p.getCreatedAt(),
                count, p.getUserId().equals(viewerId), rs);
    }

    private ReplyResponse toReply(PeerReply r, Long viewerId) {
        return new ReplyResponse(r.getId(), r.getAnonymousAlias(), r.getContent(), r.getCreatedAt(),
                r.getUserId().equals(viewerId));
    }
}
