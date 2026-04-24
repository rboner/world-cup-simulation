-- Singleton tournament row (stage=SETUP; group draw happens on first backend boot, see §7 of spec).
INSERT INTO tournament (id, name, stage, tournament_version)
VALUES (1, 'FIFA World Cup 2026', 'SETUP', 1);

-- 12 empty groups, one per letter A–L. Teams assigned by the group-draw service (Plan 4).
INSERT INTO groups (name, tournament_id) VALUES
  ('A', 1), ('B', 1), ('C', 1), ('D', 1), ('E', 1), ('F', 1),
  ('G', 1), ('H', 1), ('I', 1), ('J', 1), ('K', 1), ('L', 1);
