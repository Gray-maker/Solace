package com.mwus.service;

import static com.mwus.dto.JournalDtos.*;

import com.mwus.entity.JournalEntry;
import com.mwus.exception.ResourceNotFoundException;
import com.mwus.repository.JournalEntryRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Private journaling: create, read, edit and delete, always scoped to the owner. */
@Service
public class JournalService {

    public static final List<String> PROMPTS = List.of(
            "What made you feel particularly happy today?",
            "What challenged you today?",
            "What is one thing you are grateful for?",
            "What would you like to approach differently tomorrow?",
            "What is something you wish someone understood about your day?");

    private final JournalEntryRepository journal;

    public JournalService(JournalEntryRepository journal) { this.journal = journal; }

    public JournalResponse create(Long userId, JournalRequest req) {
        JournalEntry j = new JournalEntry();
        j.setUserId(userId);
        j.setTitle(req.title().trim());
        j.setContent(req.content());
        return JournalResponse.from(journal.save(j));
    }

    public List<JournalResponse> list(Long userId) {
        return journal.findByUserIdOrderByCreatedAtDesc(userId).stream().map(JournalResponse::from).toList();
    }

    public JournalResponse get(Long userId, Long id) {
        return JournalResponse.from(owned(userId, id));
    }

    public JournalResponse update(Long userId, Long id, JournalRequest req) {
        JournalEntry j = owned(userId, id);
        j.setTitle(req.title().trim());
        j.setContent(req.content());
        return JournalResponse.from(journal.save(j));
    }

    public void delete(Long userId, Long id) {
        journal.delete(owned(userId, id));
    }

    private JournalEntry owned(Long userId, Long id) {
        return journal.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found."));
    }
}
