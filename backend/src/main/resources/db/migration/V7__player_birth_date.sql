-- V7__player_birth_date.sql
-- Replace the static `age` field with a stored birth date so the value computed
-- by Player.getAge() advances as real time passes.
--
-- Backfill heuristic: assume the V4 Kaggle EA FC 25 dataset is as-of 2024-08-01
-- (the 25/26 EA FC season cutoff), so birth_date = 2024-08-01 minus stored age.
-- This is accurate to within ~6 months for any given player; close enough that
-- the simulator's "career arc" logic stays sane and the age column ticks
-- forward correctly over time.
--
-- The `age` column is kept (now nullable) so existing INSERTs in V4/V6 still
-- compile; the entity prefers birth_date when present.

ALTER TABLE player ADD COLUMN birth_date DATE;

UPDATE player SET birth_date = DATEADD('YEAR', -age, DATE '2024-08-01')
 WHERE birth_date IS NULL;

ALTER TABLE player ALTER COLUMN age SET NULL;
