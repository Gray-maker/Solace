package com.mwus.controller;

import static com.mwus.dto.ReflectionDtos.*;

import com.mwus.security.AuthenticatedUser;
import com.mwus.service.ReflectionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reflection")
public class ReflectionController {

    private final ReflectionService reflection;

    public ReflectionController(ReflectionService reflection) { this.reflection = reflection; }

    @GetMapping("/prompt")
    public Map<String, String> prompt() {
        return Map.of("prompt", reflection.randomPrompt());
    }

    @PostMapping
    public ReflectionResponse reflect(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody ReflectionRequest req) {
        return reflection.reflect(me.id(), req);
    }

    @GetMapping("/history")
    public List<HistoryItem> history(@AuthenticationPrincipal AuthenticatedUser me) {
        return reflection.history(me.id());
    }
}
