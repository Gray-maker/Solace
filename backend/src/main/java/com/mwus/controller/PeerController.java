package com.mwus.controller;

import static com.mwus.dto.PeerDtos.*;

import com.mwus.security.AuthenticatedUser;
import com.mwus.service.PeerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/peer/posts")
public class PeerController {

    private final PeerService peer;

    public PeerController(PeerService peer) { this.peer = peer; }

    @GetMapping
    public List<PostResponse> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return peer.list(me.id());
    }

    @GetMapping("/{id}")
    public PostResponse get(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        return peer.get(me.id(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse create(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody PostRequest req) {
        return peer.createPost(me.id(), req);
    }

    @PostMapping("/{id}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public ReplyResponse reply(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id,
                               @Valid @RequestBody ReplyRequest req) {
        return peer.reply(me.id(), id, req);
    }

    @PostMapping("/{id}/report")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<Void> report(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id,
                                       @Valid @RequestBody ReportRequest req) {
        peer.report(me.id(), id, req);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
