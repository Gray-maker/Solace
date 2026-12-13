package com.mwus.service;

import static com.mwus.dto.MoodDtos.*;

import com.mwus.entity.MoodEntry;
import com.mwus.exception.*;
import com.mwus.repository.MoodEntryRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

/** Mood tracking. Every query includes the owner's user id, which is what keeps users' data isolated. */
@Service
public class MoodService {

    private final MoodEntryRepository moods;

    public MoodService(MoodEntryRepository moods) { this.moods = moods; }

    public MoodResponse create(Long userId, MoodRequest req) {
        LocalDateTime when = req.recordedAt() == null ? LocalDateTime.now() : req.recordedAt();
        if (when.isAfter(LocalDateTime.now().plusMinutes(5))) {
            throw new BadRequestException("A mood cannot be recorded in the future.");
        }
        MoodEntry m = new MoodEntry();
        m.setUserId(userId);
        m.setMood(req.mood());
        m.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        m.setRecordedAt(when);
        return MoodResponse.from(moods.save(m));
    }

    public List<MoodResponse> list(Long userId) {
        return moods.findByUserIdOrderByRecordedAtDesc(userId).stream().map(MoodResponse::from).toList();
    }

    public void delete(Long userId, Long id) {
        // Someone else's entry looks exactly like a missing one (404), so ids cannot be probed.
        MoodEntry m = moods.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Mood entry not found."));
        moods.delete(m);
    }
}
