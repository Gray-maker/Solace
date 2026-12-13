"""Central settings and constants for the Streamlit frontend."""
import os

APP_NAME = "MWUS"
APP_TAGLINE = "Mental Wellness Upkeep System"

# Where the Java backend lives. Override with the MWUS_API_URL environment variable.
API_BASE_URL = os.environ.get("MWUS_API_URL", "http://localhost:8080").rstrip("/")
REQUEST_TIMEOUT_SECONDS = 10

# Mood code (as used by the backend) -> (label shown to the user, emoji, rough score for the chart).
# The score is only a simple way to draw a trend line. It is NOT a clinical measurement.
MOODS = {
    "VERY_HAPPY": ("Very happy", "😄", 5),
    "HAPPY": ("Happy", "🙂", 4),
    "NEUTRAL": ("Neutral", "😐", 3),
    "TIRED": ("Tired", "😴", 2),
    "ANXIOUS": ("Anxious", "😟", 2),
    "STRESSED": ("Stressed", "😣", 2),
    "SAD": ("Sad", "😢", 1),
    "ANGRY": ("Angry", "😠", 1),
}

# Resource category code -> label
CATEGORIES = {
    "STRESS_MANAGEMENT": "Stress management",
    "ACADEMIC_PRESSURE": "Academic pressure",
    "SLEEP_HABITS": "Healthy sleep habits",
    "EMOTIONAL_WELLBEING": "Emotional well-being",
    "TIME_MANAGEMENT": "Time management",
    "SELF_CARE": "Self-care",
    "PROFESSIONAL_SUPPORT": "Seeking professional support",
}

PRIVACY_NOTICE = """
**How MWUS treats your information**

- Your **journal entries, mood entries and reflection chats are private**. Other students cannot see them, and
  administrators have no screen or API for reading them (they only see overall *counts*).
- Passwords are stored only as BCrypt hashes.
- In **Peer Support** other students see only your *anonymous alias*. Your account is still linked to your posts
  in the database so that moderators can deal with abuse and keep the community safe. This is
  *pseudonymity*, not complete anonymity.
- The reflection assistant is a simple **rule-based tool that runs on this server**. Your text is not sent to any
  external AI service.
- MWUS is a **wellness-support tool, not a medical service**. It cannot diagnose or treat anything and does not
  replace a counsellor or doctor.
"""

CRISIS_NOTE = (
    "If you feel unsafe or might harm yourself, please contact your local emergency number or a trusted person "
    "right now, and reach out to your campus counselling service."
)

COMMUNITY_GUIDELINES = """
1. Be kind and respectful. We are all here to support each other.
2. Do not share names, phone numbers, emails or other identifying details: yours or anyone else's.
3. No bullying, harassment, hate or discrimination.
4. Do not give medical advice or tell people to stop treatment. Encourage professional help instead.
5. Use the **Report** button for anything that worries you. Moderators will review it.
6. If someone says they may harm themselves, encourage them to contact a counsellor or emergency services.
"""
