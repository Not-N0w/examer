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

ALTER TABLE users ADD COLUMN IF NOT EXISTS time_offset_ms bigint NOT NULL DEFAULT 0;

CREATE OR REPLACE FUNCTION user_today(p_user_id bigint) RETURNS date LANGUAGE sql AS '
    SELECT ((now() + time_offset_ms * interval ''1 millisecond'') AT TIME ZONE timezone)::date
    FROM users WHERE id = p_user_id';

CREATE OR REPLACE FUNCTION apply_user_time() RETURNS trigger LANGUAGE plpgsql AS '
DECLARE
    shift_by interval;
BEGIN
    SELECT time_offset_ms * interval ''1 millisecond'' INTO shift_by
    FROM users WHERE id = (to_jsonb(NEW) ->> TG_ARGV[0])::bigint;
    IF shift_by IS NULL OR shift_by = interval ''0'' THEN RETURN NEW; END IF;
    IF TG_TABLE_NAME = ''card_answer'' THEN
        NEW.answered_at := NEW.answered_at + shift_by;
    ELSIF TG_TABLE_NAME = ''exam_member'' THEN
        NEW.joined_at := NEW.joined_at + shift_by;
    ELSIF TG_OP = ''UPDATE'' THEN
        NEW.reviewed_at := NEW.reviewed_at + shift_by;
    ELSE
        NEW.created_at := NEW.created_at + shift_by;
    END IF;
    RETURN NEW;
END;';

CREATE OR REPLACE TRIGGER answer_time BEFORE INSERT ON card_answer
    FOR EACH ROW EXECUTE FUNCTION apply_user_time('user_id');
CREATE OR REPLACE TRIGGER note_time BEFORE INSERT ON note
    FOR EACH ROW EXECUTE FUNCTION apply_user_time('user_id');
CREATE OR REPLACE TRIGGER card_time BEFORE INSERT ON card
    FOR EACH ROW EXECUTE FUNCTION apply_user_time('author_id');
CREATE OR REPLACE TRIGGER exam_time BEFORE INSERT ON exam
    FOR EACH ROW EXECUTE FUNCTION apply_user_time('owner_id');
CREATE OR REPLACE TRIGGER member_time BEFORE INSERT ON exam_member
    FOR EACH ROW EXECUTE FUNCTION apply_user_time('user_id');
CREATE OR REPLACE TRIGGER request_time BEFORE INSERT ON change_request
    FOR EACH ROW EXECUTE FUNCTION apply_user_time('author_id');
CREATE OR REPLACE TRIGGER review_time BEFORE UPDATE OF reviewed_at ON change_request
    FOR EACH ROW WHEN (OLD.reviewed_at IS NULL AND NEW.reviewed_at IS NOT NULL)
    EXECUTE FUNCTION apply_user_time('moderator_id');
