package com.mwus.service;

import static com.mwus.dto.ReflectionDtos.*;

import com.mwus.entity.ReflectionSession;
import com.mwus.repository.ReflectionSessionRepository;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Service;

/**
 * Runs the reflection assistant and saves each exchange privately for the owner.
 * Journal entries are NOT read here and are never sent anywhere: only the text the user types into the
 * Reflection page is processed.
 */
@Service
public class ReflectionService {

    private final ReflectionEngine engine;
    private final ReflectionSessionRepository sessions;
    private final Random random = new Random();

    public ReflectionService(ReflectionEngine engine, ReflectionSessionRepository sessions) {
        this.engine = engine;
        this.sessions = sessions;
    }

    public String randomPrompt() {
        return JournalService.PROMPTS.get(random.nextInt(JournalService.PROMPTS.size()));
    }

    public ReflectionResponse reflect(Long userId, ReflectionRequest req) {
        String prompt = req.prompt() == null || req.prompt().isBlank() ? randomPrompt() : req.prompt().trim();
        ReflectionEngine.Result r = engine.respond(prompt, req.userResponse());

        ReflectionSession s = new ReflectionSession();
        s.setUserId(userId);
        s.setPrompt(prompt);
        s.setUserResponse(req.userResponse());
        s.setAssistantResponse(r.reply());
        sessions.save(s);
        return new ReflectionResponse(s.getId(), prompt, s.getUserResponse(), r.reply(),
                r.supportAlert(), r.suggestedCategory(), s.getCreatedAt());
    }

    public List<HistoryItem> history(Long userId) {
        return sessions.findByUserIdOrderByCreatedAtDesc(userId).stream().map(HistoryItem::from).toList();
    }
}
