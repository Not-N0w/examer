ALTER TABLE plan_item ADD COLUMN IF NOT EXISTS session_step integer CHECK (session_step > 0);

CREATE TABLE IF NOT EXISTS study_session_step (
    id bigserial PRIMARY KEY,
    plan_item_id bigint NOT NULL REFERENCES plan_item (id) ON DELETE CASCADE,
    step_number integer NOT NULL CHECK (step_number > 0),
    phase varchar(20) NOT NULL CHECK (phase IN ('REVIEW', 'LEARN', 'MIXED')),
    card_id bigint NOT NULL REFERENCES card (id) ON DELETE CASCADE,
    UNIQUE (plan_item_id, step_number)
);

CREATE INDEX IF NOT EXISTS idx_study_session_step_card ON study_session_step (card_id);

ALTER TABLE change_request ADD COLUMN IF NOT EXISTS original_answer text;

CREATE OR REPLACE TRIGGER exam_check_stage
    BEFORE UPDATE OF stage ON exam
    FOR EACH ROW
    WHEN (NOT (old.stage = 'FILLING' AND new.stage = 'FINISHED'))
    EXECUTE FUNCTION trg_exam_check_stage();

ALTER TABLE users ADD COLUMN IF NOT EXISTS manual_priorities boolean;

UPDATE users u
SET manual_priorities = EXISTS (
    SELECT 1
    FROM (
        SELECT priority, lag(priority) OVER (ORDER BY joined_at, exam_id) AS previous
        FROM exam_member WHERE user_id = u.id AND NOT is_blocked
    ) m
    WHERE priority <= previous
)
WHERE manual_priorities IS NULL;

ALTER TABLE users ALTER COLUMN manual_priorities SET DEFAULT false;
ALTER TABLE users ALTER COLUMN manual_priorities SET NOT NULL;

UPDATE card_progress p
SET next_review = (a.last_answer AT TIME ZONE u.timezone)::date +
    CASE WHEN p.coef < 0.5 THEN 1 WHEN p.coef < 0.75 THEN 2 WHEN p.coef < 0.9 THEN 4 ELSE 7 END
FROM users u JOIN (
    SELECT user_id, card_id, max(answered_at) AS last_answer
    FROM card_answer GROUP BY user_id, card_id
) a ON a.user_id = u.id
WHERE p.card_id = a.card_id AND p.user_id = a.user_id AND p.coef > 0 AND p.next_review IS NULL;

ALTER TABLE users ADD COLUMN IF NOT EXISTS email_verified boolean NOT NULL DEFAULT false;
ALTER TABLE users ADD COLUMN IF NOT EXISTS reminders_enabled boolean NOT NULL DEFAULT false;

CREATE TABLE IF NOT EXISTS email_verification (
    email varchar(255) PRIMARY KEY,
    user_id bigint REFERENCES users (id) ON DELETE CASCADE,
    code_hash varchar(100) NOT NULL,
    sent_at timestamptz NOT NULL DEFAULT now(),
    attempts_left integer NOT NULL DEFAULT 5
);

CREATE TABLE IF NOT EXISTS notification (
    id bigserial PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type varchar(20) NOT NULL,
    text text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT notification_type_values CHECK (
        type IN ('REMINDER', 'AT_RISK', 'PLAN_REBUILT', 'CHANGE_ACCEPTED', 'CHANGE_REJECTED', 'CARD_FIXED')
    )
);

ALTER TABLE notification ADD COLUMN IF NOT EXISTS reminder_day date;
CREATE INDEX IF NOT EXISTS idx_notification_user_created ON notification (user_id, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS notification_reminder_day_uq
    ON notification (user_id, reminder_day) WHERE type = 'REMINDER';
