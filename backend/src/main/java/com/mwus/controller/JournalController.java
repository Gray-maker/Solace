package com.mwus.controller;

import static com.mwus.dto.JournalDtos.*;

import com.mwus.security.AuthenticatedUser;
import com.mwus.service.JournalService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/journal")
public class JournalController {

    private final JournalService journal;

    public JournalController(JournalService journal) { this.journal = journal; }

    @GetMapping("/prompts")
    public List<String> prompts() {
        return JournalService.PROMPTS;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JournalResponse create(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody JournalRequest req) {
        return journal.create(me.id(), req);
    }

    @GetMapping
    public List<JournalResponse> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return journal.list(me.id());
    }

    @GetMapping("/{id}")
    public JournalResponse get(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        return journal.get(me.id(), id);
    }

    @PutMapping("/{id}")
    public JournalResponse update(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id,
                                  @Valid @RequestBody JournalRequest req) {
        return journal.update(me.id(), id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        journal.delete(me.id(), id);
        return ResponseEntity.noContent().build();
    }
}
