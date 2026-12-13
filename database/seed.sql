-- =============================================================================
-- MWUS seed data.   Run AFTER schema.sql:   mysql -u root -p mwus_db < database/seed.sql
--
-- ALL DATA BELOW IS SYNTHETIC (invented for demonstration). It is NOT research data
-- and does not describe any real person. Run this file only ONCE.
--
-- Demo login (development only!):  synthetic.student@example.com  /  DemoPass123
-- Do NOT load the demo user into any shared or public deployment.
-- The administrator is created by the backend from environment variables, not here.
-- =============================================================================
USE mwus_db;

-- ---- Synthetic users -------------------------------------------------------
INSERT INTO users (full_name, email, password_hash, role, account_status, anonymous_alias) VALUES
 ('Synthetic Student (demo)',  'synthetic.student@example.com', '$2a$10$3nNWWgKKSZ4hZZ0T9eFSteKATGvgQQM4lAcKL/Ysdw7C9scwxjXDy', 'STUDENT', 'ACTIVE', 'Calm-Otter-0001'),
 ('Synthetic Peer (demo)',     'synthetic.peer@example.com',    '$2a$10$3nNWWgKKSZ4hZZ0T9eFSteKATGvgQQM4lAcKL/Ysdw7C9scwxjXDy', 'STUDENT', 'ACTIVE', 'Kind-Heron-0002');

SET @demo := (SELECT id FROM users WHERE email = 'synthetic.student@example.com');
SET @peer := (SELECT id FROM users WHERE email = 'synthetic.peer@example.com');

-- ---- Synthetic mood entries (one per day for the last 6 days) ---------------
INSERT INTO mood_entries (user_id, mood, description, recorded_at) VALUES
 (@demo, 'STRESSED',   '[synthetic] Busy week with assignments.',    DATE_SUB(NOW(), INTERVAL 6 DAY)),
 (@demo, 'TIRED',      '[synthetic] Did not sleep well.',            DATE_SUB(NOW(), INTERVAL 5 DAY)),
 (@demo, 'NEUTRAL',    NULL,                                         DATE_SUB(NOW(), INTERVAL 4 DAY)),
 (@demo, 'HAPPY',      '[synthetic] Good study session with friends.', DATE_SUB(NOW(), INTERVAL 3 DAY)),
 (@demo, 'ANXIOUS',    '[synthetic] Presentation tomorrow.',         DATE_SUB(NOW(), INTERVAL 2 DAY)),
 (@demo, 'VERY_HAPPY', '[synthetic] Presentation went well!',        DATE_SUB(NOW(), INTERVAL 1 DAY));

-- ---- Synthetic journal entry ------------------------------------------------
INSERT INTO journal_entries (user_id, title, content) VALUES
 (@demo, '[synthetic] A small win',
  'This is a made-up demo entry. Today I finished a task I had been avoiding, and it felt lighter afterwards.');

-- ---- Synthetic peer-support thread ------------------------------------------
INSERT INTO peer_posts (user_id, anonymous_alias, title, content) VALUES
 (@peer, 'Kind-Heron-0002', '[synthetic] How do you cope with exam week?',
  'This is a made-up demo post. What small routines help you stay steady when deadlines pile up?');
SET @post := LAST_INSERT_ID();
INSERT INTO peer_replies (post_id, user_id, anonymous_alias, content) VALUES
 (@post, @demo, 'Calm-Otter-0001', '[synthetic] Short walks between study blocks help me. Be kind to yourself!');

-- ---- Wellness resources (clearly labelled SAMPLE educational content) -------
INSERT INTO wellness_resources (title, category, description, content) VALUES
('[Sample] Understanding everyday stress', 'STRESS_MANAGEMENT',
 'Sample resource: a short introduction to common stress signals and small coping habits.',
 'SAMPLE CONTENT for demonstration. Stress is a normal response to demands. Common signs include tense muscles, racing thoughts, irritability and trouble concentrating.\n\nThings many people find helpful:\n- Slow breathing: breathe in for 4 counts, out for 6, for one or two minutes.\n- A short walk or stretch between tasks.\n- Writing down what is worrying you, then circling the parts you can act on today.\n- Talking to a friend, family member or counsellor.\n\nIf stress is affecting your daily life for weeks, consider speaking with a professional.'),
('[Sample] Managing academic pressure', 'ACADEMIC_PRESSURE',
 'Sample resource: practical ideas for coping with deadlines, exams and expectations.',
 'SAMPLE CONTENT for demonstration. Academic pressure often builds when tasks feel too big.\n\n- Break large tasks into small, concrete steps.\n- Start with a 25-minute focused block, then rest for 5 minutes.\n- Ask lecturers or classmates early when something is unclear.\n- Remember that one grade does not define your worth.\n\nYour university may offer academic support or counselling: it is fine to ask for help.'),
('[Sample] Building healthy sleep habits', 'SLEEP_HABITS',
 'Sample resource: simple routines that can support better rest.',
 'SAMPLE CONTENT for demonstration. Many students sleep less than they need.\n\n- Keep a regular sleep and wake time, even on weekends where possible.\n- Avoid screens and heavy meals shortly before bed.\n- Keep caffeine for the morning.\n- Create a short wind-down routine: dim lights, light stretching, or journaling.\n\nIf you struggle with sleep for a long time, speak to a healthcare professional.'),
('[Sample] Caring for your emotional well-being', 'EMOTIONAL_WELLBEING',
 'Sample resource: noticing and naming feelings without judging them.',
 'SAMPLE CONTENT for demonstration. All emotions give information, even uncomfortable ones.\n\n- Name what you feel: "I feel anxious" is a start.\n- Notice where you feel it in your body.\n- Ask what you need: rest, company, movement, or a break.\n- Share with someone you trust.\n\nThis app cannot diagnose or treat any condition. If you are struggling, please reach out to a counsellor or doctor.'),
('[Sample] Time management for students', 'TIME_MANAGEMENT',
 'Sample resource: planning your week so important things get done without burning out.',
 'SAMPLE CONTENT for demonstration.\n\n- Write down all commitments, then pick your top three for each day.\n- Put study blocks, meals, sleep and rest in your calendar.\n- Do the hardest task when your energy is highest.\n- Leave gaps: plans rarely run exactly on time.\n\nReview your plan each Sunday and adjust.'),
('[Sample] Everyday self-care ideas', 'SELF_CARE',
 'Sample resource: small, realistic ways to look after yourself.',
 'SAMPLE CONTENT for demonstration. Self-care does not need to be big.\n\n- Drink water and eat regular meals.\n- Move your body in a way you enjoy.\n- Spend time with people who make you feel safe.\n- Schedule something enjoyable each week.\n- Say no to extra commitments when you are already stretched.'),
('[Sample] When and how to seek professional support', 'PROFESSIONAL_SUPPORT',
 'Sample resource: signs it may be time to talk to a counsellor or doctor, and how to start.',
 'SAMPLE CONTENT for demonstration. Consider professional support if low mood, anxiety or stress last for weeks, affect your studies, sleep or relationships, or if you feel unsafe.\n\nHow to start:\n- Contact your university counselling service or student health centre.\n- Speak to a doctor or another qualified health professional.\n- Tell a trusted person so they can support you.\n\nIf you might be in immediate danger, contact your local emergency number right away. Replace this paragraph with the real contact details of services in your area before sharing this app with others.');
