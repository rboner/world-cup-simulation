-- V6__real_squads_irn_uzb_qat_irq.sql
-- The Kaggle EA FC 25 dataset has thin rosters for Iran, Uzbekistan, Qatar,
-- and Iraq, so V4 padded them with "Generic POS N" placeholders. Replace those
-- placeholders with real call-ups sourced from ESPN squad pages (April 2026).
-- Attributes are intentionally low-end position averages — these are tier-3/4
-- nations and the sim shouldn't pretend otherwise.

-- 1) Drop the generics for these four teams
DELETE FROM player WHERE name LIKE 'Generic %' AND team_id IN (
    SELECT id FROM team WHERE code IN ('IRN', 'UZB', 'QAT', 'IRQ')
);

-- 2) IRAN — fill 6 missing slots (CM, ST, ST, GK, CB, FB)
INSERT INTO player (team_id, name, position, sub_position, age, jersey_number, attributes, photo_url) VALUES
  ((SELECT id FROM team WHERE code='IRN'), 'Mehdi Torabi',         'MID', 'CM', 30, NULL, '{"aggression":12,"composure":13,"finishing":11,"heading":10,"pace":13,"passing":13,"positioning":12,"shooting":11,"stamina":14,"tackling":11}', NULL),
  ((SELECT id FROM team WHERE code='IRN'), 'Alireza Jahanbakhsh',  'ATT', 'ST', 31, NULL, '{"aggression":11,"composure":13,"finishing":13,"heading":11,"pace":14,"passing":12,"positioning":13,"shooting":13,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='IRN'), 'Saman Ghoddos',        'ATT', 'ST', 32, NULL, '{"aggression":11,"composure":13,"finishing":13,"heading":10,"pace":13,"passing":12,"positioning":13,"shooting":13,"stamina":12,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='IRN'), 'Alireza Beiranvand',   'GK',  'GK', 33, NULL, '{"aerial_ability":12,"aggression":8,"composure":12,"handling":12,"positioning":12,"reflexes":12,"stamina":9}', NULL),
  ((SELECT id FROM team WHERE code='IRN'), 'Shoja Khalilzadeh',    'DEF', 'CB', 36, NULL, '{"aggression":13,"composure":12,"finishing":6,"heading":14,"pace":10,"passing":10,"positioning":11,"shooting":7,"stamina":12,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='IRN'), 'Ramin Rezaeian',       'DEF', 'FB', 35, NULL, '{"aggression":13,"composure":12,"finishing":9,"heading":11,"pace":13,"passing":12,"positioning":11,"shooting":10,"stamina":13,"tackling":12}', NULL);

-- 3) UZBEKISTAN — fill 11 missing slots
INSERT INTO player (team_id, name, position, sub_position, age, jersey_number, attributes, photo_url) VALUES
  ((SELECT id FROM team WHERE code='UZB'), 'Khojiakbar Alijonov',     'DEF', 'FB', 27, NULL, '{"aggression":13,"composure":12,"finishing":9,"heading":11,"pace":14,"passing":12,"positioning":11,"shooting":10,"stamina":14,"tackling":12}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Jamshid Iskanderov',      'MID', 'DM', 31, NULL, '{"aggression":14,"composure":13,"finishing":9,"heading":12,"pace":12,"passing":13,"positioning":13,"shooting":10,"stamina":14,"tackling":14}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Odiljon Xamrobekov',      'MID', 'CM', 28, NULL, '{"aggression":12,"composure":13,"finishing":11,"heading":10,"pace":13,"passing":13,"positioning":12,"shooting":11,"stamina":14,"tackling":11}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Dostonbek Khamdamov',     'MID', 'AM', 29, NULL, '{"aggression":10,"composure":14,"finishing":13,"heading":9,"pace":14,"passing":14,"positioning":13,"shooting":13,"stamina":13,"tackling":9}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Oston Urunov',            'ATT', 'WG', 25, NULL, '{"aggression":11,"composure":13,"finishing":13,"heading":9,"pace":16,"passing":13,"positioning":13,"shooting":13,"stamina":14,"tackling":8}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Akmal Mozgovoy',          'MID', 'CM', 24, NULL, '{"aggression":12,"composure":13,"finishing":11,"heading":10,"pace":13,"passing":13,"positioning":12,"shooting":11,"stamina":14,"tackling":11}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Igor Sergeev',            'ATT', 'ST', 33, NULL, '{"aggression":12,"composure":13,"finishing":14,"heading":13,"pace":13,"passing":11,"positioning":13,"shooting":14,"stamina":12,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Alisher Odilov',          'ATT', 'ST', 25, NULL, '{"aggression":12,"composure":12,"finishing":13,"heading":12,"pace":14,"passing":11,"positioning":12,"shooting":13,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Botirali Ergashev',       'GK',  'GK', 31, NULL, '{"aerial_ability":12,"aggression":8,"composure":12,"handling":12,"positioning":12,"reflexes":12,"stamina":9}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Rustamjon Ashurmatov',    'DEF', 'CB', 28, NULL, '{"aggression":13,"composure":12,"finishing":6,"heading":13,"pace":11,"passing":10,"positioning":11,"shooting":7,"stamina":13,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='UZB'), 'Farrukh Sayfiev',         'DEF', 'FB', 27, NULL, '{"aggression":13,"composure":12,"finishing":9,"heading":11,"pace":14,"passing":12,"positioning":11,"shooting":10,"stamina":14,"tackling":12}', NULL);

-- 4) QATAR — fill all 15 slots (no real players in V4 seed)
INSERT INTO player (team_id, name, position, sub_position, age, jersey_number, attributes, photo_url) VALUES
  ((SELECT id FROM team WHERE code='QAT'), 'Meshaal Barsham',  'GK',  'GK', 28, NULL, '{"aerial_ability":13,"aggression":8,"composure":13,"handling":13,"positioning":13,"reflexes":13,"stamina":10}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Boualem Khoukhi',  'DEF', 'CB', 35, NULL, '{"aggression":13,"composure":13,"finishing":7,"heading":13,"pace":11,"passing":11,"positioning":12,"shooting":8,"stamina":13,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Lucas Mendes',     'DEF', 'FB', 32, NULL, '{"aggression":13,"composure":13,"finishing":9,"heading":11,"pace":13,"passing":12,"positioning":11,"shooting":10,"stamina":13,"tackling":12}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Bassam Al-Rawi',   'DEF', 'CB', 28, NULL, '{"aggression":13,"composure":12,"finishing":6,"heading":13,"pace":12,"passing":11,"positioning":12,"shooting":7,"stamina":13,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Ró-Ró',            'DEF', 'FB', 33, NULL, '{"aggression":13,"composure":13,"finishing":10,"heading":11,"pace":14,"passing":13,"positioning":11,"shooting":11,"stamina":14,"tackling":12}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Assim Madibo',     'MID', 'DM', 28, NULL, '{"aggression":14,"composure":13,"finishing":9,"heading":11,"pace":12,"passing":13,"positioning":13,"shooting":10,"stamina":14,"tackling":14}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Karim Boudiaf',    'MID', 'CM', 35, NULL, '{"aggression":12,"composure":13,"finishing":11,"heading":11,"pace":12,"passing":13,"positioning":13,"shooting":11,"stamina":13,"tackling":12}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Akram Afif',       'MID', 'AM', 29, NULL, '{"aggression":11,"composure":15,"finishing":15,"heading":9,"pace":15,"passing":15,"positioning":14,"shooting":14,"stamina":14,"tackling":9}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Edmílson Junior',  'ATT', 'WG', 31, NULL, '{"aggression":11,"composure":13,"finishing":13,"heading":9,"pace":16,"passing":13,"positioning":13,"shooting":13,"stamina":14,"tackling":8}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Ahmed Fathi',      'MID', 'CM', 30, NULL, '{"aggression":12,"composure":13,"finishing":11,"heading":10,"pace":13,"passing":13,"positioning":12,"shooting":11,"stamina":14,"tackling":11}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Almoez Ali',       'ATT', 'ST', 30, NULL, '{"aggression":12,"composure":14,"finishing":15,"heading":14,"pace":14,"passing":12,"positioning":14,"shooting":15,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Hassan Al-Haydos', 'ATT', 'ST', 35, NULL, '{"aggression":12,"composure":13,"finishing":13,"heading":12,"pace":12,"passing":12,"positioning":13,"shooting":13,"stamina":12,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Shehab Ellethy',   'GK',  'GK', 30, NULL, '{"aerial_ability":12,"aggression":8,"composure":12,"handling":12,"positioning":12,"reflexes":12,"stamina":9}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Niall Mason',      'DEF', 'CB', 27, NULL, '{"aggression":13,"composure":12,"finishing":6,"heading":13,"pace":12,"passing":11,"positioning":11,"shooting":7,"stamina":13,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='QAT'), 'Eisa Palangi',     'DEF', 'FB', 26, NULL, '{"aggression":13,"composure":12,"finishing":9,"heading":11,"pace":14,"passing":12,"positioning":11,"shooting":10,"stamina":14,"tackling":12}', NULL);

-- 5) IRAQ — fill 5 missing slots (ST, ST, GK, CB, FB)
INSERT INTO player (team_id, name, position, sub_position, age, jersey_number, attributes, photo_url) VALUES
  ((SELECT id FROM team WHERE code='IRQ'), 'Aymen Hussein',         'ATT', 'ST', 30, NULL, '{"aggression":13,"composure":13,"finishing":14,"heading":14,"pace":13,"passing":11,"positioning":13,"shooting":14,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='IRQ'), 'Mohannad Ali Kadhim',   'ATT', 'ST', 27, NULL, '{"aggression":12,"composure":13,"finishing":14,"heading":13,"pace":14,"passing":11,"positioning":13,"shooting":14,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='IRQ'), 'Fahad Talib Raheem',    'GK',  'GK', 32, NULL, '{"aerial_ability":12,"aggression":8,"composure":12,"handling":12,"positioning":12,"reflexes":12,"stamina":9}', NULL),
  ((SELECT id FROM team WHERE code='IRQ'), 'Frans Dhia Haddad',     'DEF', 'CB', 28, NULL, '{"aggression":13,"composure":12,"finishing":6,"heading":13,"pace":11,"passing":10,"positioning":11,"shooting":7,"stamina":13,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='IRQ'), 'Maytham Jabbar',        'DEF', 'FB', 27, NULL, '{"aggression":13,"composure":12,"finishing":9,"heading":11,"pace":14,"passing":12,"positioning":11,"shooting":10,"stamina":14,"tackling":12}', NULL);
