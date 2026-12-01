-- Align SMALLINT columns with Java Integer mappings for Hibernate schema validation
ALTER TABLE audio_chunks ALTER COLUMN chunk_index TYPE INTEGER;
ALTER TABLE jobs ALTER COLUMN progress_pct TYPE INTEGER;
ALTER TABLE jobs ALTER COLUMN attempts TYPE INTEGER;
ALTER TABLE job_steps ALTER COLUMN attempt TYPE INTEGER;
ALTER TABLE quiz_attempts ALTER COLUMN score TYPE INTEGER;
ALTER TABLE quiz_attempts ALTER COLUMN total_questions TYPE INTEGER;
