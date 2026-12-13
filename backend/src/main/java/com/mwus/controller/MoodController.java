package com.mwus.controller;

import static com.mwus.dto.MoodDtos.*;

import com.mwus.security.AuthenticatedUser;
import com.mwus.service.MoodService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/moods")
public class MoodController {

    private final MoodService moods;

    public MoodController(MoodService moods) { this.moods = moods; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MoodResponse create(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody MoodRequest req) {
        return moods.create(me.id(), req);
    }

    @GetMapping
    public List<MoodResponse> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return moods.list(me.id());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        moods.delete(me.id(), id);
        return ResponseEntity.noContent().build();
    }
}
