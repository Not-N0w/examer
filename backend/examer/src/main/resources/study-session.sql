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
