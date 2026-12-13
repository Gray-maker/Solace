package com.mwus.service;

import com.mwus.entity.ResourceCategory;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * A deliberately simple, transparent assistant based on keyword rules.
 *
 * Design rules (from the project brief): it never diagnoses, never talks about medication, uses tentative
 * wording ("it sounds like", "might"), asks open reflective questions, suggests a resource category, and
 * encourages real-world support. It is NOT a therapist and says so.
 */
@Component
public class RuleBasedReflectionEngine implements ReflectionEngine {

    /** Phrases that trigger the support message. This is a basic safety net, not a clinical tool. */
    private static final List<String> URGENT_PHRASES = List.of(
            "suicid", "kill myself", "end my life", "want to die", "don't want to live", "dont want to live",
            "hurt myself", "harm myself", "self-harm", "self harm", "no reason to live", "better off dead");

    /** Theme -> (keywords, reflective question, category). LinkedHashMap keeps the check order stable. */
    private record Theme(List<String> keywords, String acknowledgement, String question, ResourceCategory category) { }

    private static final Map<String, Theme> THEMES = new LinkedHashMap<>();
    static {
        THEMES.put("academic", new Theme(
                List.of("exam", "assignment", "deadline", "grade", "gpa", "coursework", "thesis", "dissertation", "lecturer", "study"),
                "It sounds like academic demands are weighing on you right now.",
                "Which single task feels most pressing, and what is one small step you could take on it today?",
                ResourceCategory.ACADEMIC_PRESSURE));
        THEMES.put("sleep", new Theme(
                List.of("sleep", "insomnia", "can't sleep", "cant sleep", "exhausted", "tired", "up all night"),
                "It sounds like rest has been difficult lately.",
                "What does your evening routine look like, and is there one thing that might help you wind down?",
                ResourceCategory.SLEEP_HABITS));
        THEMES.put("time", new Theme(
                List.of("procrastinat", "no time", "behind", "schedule", "time management", "too much to do"),
                "It sounds like there is a lot competing for your time.",
                "If you could protect one hour tomorrow for what matters most, what would you use it for?",
                ResourceCategory.TIME_MANAGEMENT));
        THEMES.put("stress", new Theme(
                List.of("stress", "overwhelm", "anxious", "anxiety", "worried", "worry", "panic", "pressure", "nervous"),
                "It sounds like you may be carrying a lot of tension at the moment.",
                "Where do you notice this feeling in your day, and what has helped you cope, even a little, before?",
                ResourceCategory.STRESS_MANAGEMENT));
        THEMES.put("low", new Theme(
                List.of("sad", "lonely", "alone", "down", "cry", "hopeless", "empty", "angry", "frustrated", "upset"),
                "Thank you for putting that into words. These feelings can be heavy to hold.",
                "What do you feel you need most right now: to be heard, to rest, or to do something different?",
                ResourceCategory.EMOTIONAL_WELLBEING));
        THEMES.put("positive", new Theme(
                List.of("happy", "grateful", "proud", "excited", "good day", "better", "relieved"),
                "It is lovely to hear something positive in your reflection.",
                "What contributed to this, and how could you bring a little more of it into the coming days?",
                ResourceCategory.SELF_CARE));
    }

    static final String SUPPORT_MESSAGE =
            "I'm really glad you shared this, and I'm concerned about how you're feeling. I'm only a simple reflection "
          + "tool and can't provide the support you deserve right now. Please reach out to someone today: your campus "
          + "counselling service, a trusted friend or family member, or your local emergency number if you might be "
          + "in immediate danger. You do not have to go through this alone.";

    private static final String DISCLAIMER =
            "(I'm a simple, rule-based reflection tool, not a counsellor, and I can't diagnose or treat anything. "
          + "If things feel too heavy, please consider talking to a professional.)";

    @Override
    public Result respond(String prompt, String userText) {
        String text = userText.toLowerCase(Locale.ROOT);

        for (String phrase : URGENT_PHRASES) {
            if (text.contains(phrase)) {
                return new Result(SUPPORT_MESSAGE, true, ResourceCategory.PROFESSIONAL_SUPPORT);
            }
        }

        for (Theme t : THEMES.values()) {
            for (String k : t.keywords()) {
                if (text.contains(k)) {
                    String reply = t.acknowledgement() + " " + t.question()
                            + " You may find the \"" + pretty(t.category()) + "\" resources helpful. " + DISCLAIMER;
                    return new Result(reply, false, t.category());
                }
            }
        }

        String reply = "Thank you for sharing your thoughts. Taking time to reflect is a healthy habit. "
                + "What stands out to you most when you read your own words back? "
                + "You might also browse the \"Self-care\" resources for ideas. " + DISCLAIMER;
        return new Result(reply, false, ResourceCategory.SELF_CARE);
    }

    private static String pretty(ResourceCategory c) {
        String s = c.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
