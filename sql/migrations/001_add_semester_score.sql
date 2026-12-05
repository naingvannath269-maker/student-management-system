-- Run this once against an existing project database before using the teacher grade-entry screen.
ALTER TABLE scores
    ADD COLUMN IF NOT EXISTS semester_score DOUBLE PRECISION NOT NULL DEFAULT 0;
