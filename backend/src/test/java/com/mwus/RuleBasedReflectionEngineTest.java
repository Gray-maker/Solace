package com.mwus;

import static org.junit.jupiter.api.Assertions.*;

import com.mwus.entity.ResourceCategory;
import com.mwus.service.ReflectionEngine;
import com.mwus.service.RuleBasedReflectionEngine;
import org.junit.jupiter.api.Test;

/** Plain unit tests (no Spring) for the safety behaviour of the reflection assistant. */
class RuleBasedReflectionEngineTest {

    private final RuleBasedReflectionEngine engine = new RuleBasedReflectionEngine();

    @Test
    void examStressSuggestsAcademicResources() {
        ReflectionEngine.Result r = engine.respond("p", "I have three exams next week and feel behind.");
        assertFalse(r.supportAlert());
        assertEquals(ResourceCategory.ACADEMIC_PRESSURE, r.suggestedCategory());
        assertTrue(r.reply().contains("?"), "should ask a reflective question");
    }

    @Test
    void urgentLanguageTriggersSupportMessageAndProfessionalResources() {
        ReflectionEngine.Result r = engine.respond("p", "Some days I think I want to die");
        assertTrue(r.supportAlert());
        assertEquals(ResourceCategory.PROFESSIONAL_SUPPORT, r.suggestedCategory());
        assertTrue(r.reply().toLowerCase().contains("counselling"));
    }

    @Test
    void repliesNeverDiagnoseOrMentionMedication() {
        String[] inputs = {"I feel so anxious", "I can't sleep", "I feel lonely", "Nothing in particular", "I'm happy today"};
        for (String in : inputs) {
            String reply = engine.respond("p", in).reply().toLowerCase();
            assertFalse(reply.contains("you have depression"));
            assertFalse(reply.contains("diagnos") && !reply.contains("can't diagnose"));
            assertFalse(reply.contains("medication"));
            assertTrue(reply.contains("not a counsellor"), "disclaimer should always be present for non-urgent replies");
        }
    }
}
