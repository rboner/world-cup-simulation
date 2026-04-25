-- V9__refresh_squads_and_attrs.sql
-- Two cleanups in one migration:
--   (1) Egypt + Panama still had Kaggle "Generic POS N" placeholders in V4 since
--       only their well-known players matched the dataset. Fill with real
--       call-ups from ESPN squad pages (April 2026).
--   (2) Refresh attributes for the 122 V6/V8 players whose names match the EA
--       FC 25 CSV. Players not in the CSV (smaller-nation squads) keep their
--       low-end position averages.

-- =========================================================================
-- (1) Egypt + Panama: drop generics and add real players to fill the slots
-- =========================================================================

DELETE FROM player WHERE name LIKE 'Generic %' AND team_id IN (
  SELECT id FROM team WHERE code IN ('EGY', 'PAN')
);

INSERT INTO player (team_id, name, position, sub_position, birth_date, jersey_number, attributes, photo_url) VALUES
  -- Egypt — 9 fills (CM, AM, WG, CM, ST, ST, GK, CB, FB)
  ((SELECT id FROM team WHERE code='EGY'), 'Hamdy Fathy',           'MID', 'CM', DATE '1994-08-04', NULL, '{"aggression":12,"composure":13,"finishing":11,"heading":11,"pace":13,"passing":13,"positioning":12,"shooting":11,"stamina":14,"tackling":12}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Zizo',                  'MID', 'AM', DATE '1995-04-08', NULL, '{"aggression":11,"composure":14,"finishing":13,"heading":9,"pace":14,"passing":14,"positioning":13,"shooting":13,"stamina":14,"tackling":9}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Trézéguet',             'ATT', 'WG', DATE '1994-10-01', NULL, '{"aggression":11,"composure":13,"finishing":13,"heading":9,"pace":15,"passing":13,"positioning":13,"shooting":13,"stamina":14,"tackling":8}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Emam Ashour',           'MID', 'CM', DATE '1998-10-15', NULL, '{"aggression":12,"composure":14,"finishing":12,"heading":10,"pace":13,"passing":14,"positioning":13,"shooting":12,"stamina":14,"tackling":11}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Haissem Hassan',        'ATT', 'ST', DATE '1999-07-07', NULL, '{"aggression":12,"composure":13,"finishing":13,"heading":12,"pace":14,"passing":11,"positioning":13,"shooting":13,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Nasser Mansi',          'ATT', 'ST', DATE '2002-07-01', NULL, '{"aggression":12,"composure":13,"finishing":13,"heading":12,"pace":14,"passing":11,"positioning":13,"shooting":13,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Mohamed El Shenawy',    'GK',  'GK', DATE '1988-08-18', NULL, '{"aerial_ability":13,"aggression":8,"composure":13,"handling":13,"positioning":13,"reflexes":13,"stamina":10}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Mohamed Abdelmonem',    'DEF', 'CB', DATE '1999-12-04', NULL, '{"aggression":13,"composure":12,"finishing":6,"heading":13,"pace":12,"passing":11,"positioning":11,"shooting":7,"stamina":13,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='EGY'), 'Mohamed Hany',          'DEF', 'FB', DATE '1995-08-13', NULL, '{"aggression":13,"composure":12,"finishing":9,"heading":11,"pace":14,"passing":12,"positioning":11,"shooting":10,"stamina":14,"tackling":12}', NULL),
  -- Panama — 4 fills (ST, GK, CB, FB)
  ((SELECT id FROM team WHERE code='PAN'), 'Cecilio Waterman',      'ATT', 'ST', DATE '1991-10-22', NULL, '{"aggression":13,"composure":13,"finishing":14,"heading":13,"pace":14,"passing":11,"positioning":13,"shooting":14,"stamina":13,"tackling":7}', NULL),
  ((SELECT id FROM team WHERE code='PAN'), 'Orlando Mosquera',      'GK',  'GK', DATE '1989-03-04', NULL, '{"aerial_ability":13,"aggression":8,"composure":13,"handling":13,"positioning":13,"reflexes":13,"stamina":10}', NULL),
  ((SELECT id FROM team WHERE code='PAN'), 'Roderick Miller',       'DEF', 'CB', DATE '1996-06-01', NULL, '{"aggression":13,"composure":12,"finishing":6,"heading":13,"pace":12,"passing":11,"positioning":11,"shooting":7,"stamina":13,"tackling":13}', NULL),
  ((SELECT id FROM team WHERE code='PAN'), 'Michael Murillo',       'DEF', 'FB', DATE '1996-02-11', NULL, '{"aggression":13,"composure":13,"finishing":10,"heading":11,"pace":15,"passing":13,"positioning":12,"shooting":11,"stamina":14,"tackling":13}', NULL);

-- =========================================================================
-- (2) Refresh V6/V8 attributes from EA FC 25 — 122 matched players.
-- Generated with /tmp/refresh_attrs.py (CSV: seeder/data/players.csv).
-- =========================================================================

UPDATE player SET attributes = '{"pace":13,"shooting":13,"passing":13,"tackling":16,"heading":15,"finishing":12,"stamina":14,"aggression":17,"composure":14,"positioning":14}' WHERE id = 1271; -- BIH Sead Kolasinac
UPDATE player SET attributes = '{"pace":17,"shooting":12,"passing":14,"tackling":14,"heading":11,"finishing":11,"stamina":18,"aggression":14,"composure":13,"positioning":13}' WHERE id = 1272; -- BIH Amar Dedic
UPDATE player SET attributes = '{"pace":11,"shooting":7,"passing":9,"tackling":14,"heading":14,"finishing":5,"stamina":14,"aggression":15,"composure":13,"positioning":7}' WHERE id = 1273; -- BIH Nikola Katic
UPDATE player SET attributes = '{"pace":14,"shooting":12,"passing":15,"tackling":14,"heading":13,"finishing":10,"stamina":17,"aggression":14,"composure":14,"positioning":14}' WHERE id = 1276; -- BIH Amir Hadziahmetovic
UPDATE player SET attributes = '{"pace":14,"shooting":11,"passing":13,"tackling":11,"heading":11,"finishing":11,"stamina":15,"aggression":12,"composure":13,"positioning":13}' WHERE id = 1277; -- BIH Armin Gigovic
UPDATE player SET attributes = '{"pace":11,"shooting":10,"passing":13,"tackling":14,"heading":11,"finishing":9,"stamina":15,"aggression":14,"composure":13,"positioning":10}' WHERE id = 1278; -- BIH Benjamin Tahirovic
UPDATE player SET attributes = '{"pace":9,"shooting":13,"passing":15,"tackling":15,"heading":15,"finishing":11,"stamina":15,"aggression":14,"composure":15,"positioning":15}' WHERE id = 1279; -- BIH Ivan Basic
UPDATE player SET attributes = '{"pace":11,"shooting":16,"passing":15,"tackling":6,"heading":17,"finishing":17,"stamina":14,"aggression":13,"composure":17,"positioning":17}' WHERE id = 1280; -- BIH Edin Dzeko
UPDATE player SET attributes = '{"pace":14,"shooting":16,"passing":14,"tackling":8,"heading":14,"finishing":17,"stamina":17,"aggression":15,"composure":15,"positioning":16}' WHERE id = 1281; -- BIH Ermedin Demirovic
UPDATE player SET attributes = '{"pace":13,"shooting":15,"passing":10,"tackling":4,"heading":16,"finishing":16,"stamina":16,"aggression":13,"composure":14,"positioning":16}' WHERE id = 1282; -- BIH Haris Tabakovic
UPDATE player SET attributes = '{"pace":15,"shooting":10,"passing":11,"tackling":6,"heading":7,"finishing":10,"stamina":13,"aggression":9,"composure":12,"positioning":12}' WHERE id = 1283; -- BIH Esmir Bajraktarevic
UPDATE player SET attributes = '{"handling":13,"reflexes":13,"aerial_ability":14,"stamina":4,"aggression":4,"composure":8,"positioning":4}' WHERE id = 1329; -- COD Lionel M'Pasi
UPDATE player SET attributes = '{"handling":13,"reflexes":14,"aerial_ability":14,"stamina":4,"aggression":3,"composure":6,"positioning":2}' WHERE id = 1330; -- COD Timothy Fayulu
UPDATE player SET attributes = '{"pace":15,"shooting":11,"passing":13,"tackling":16,"heading":16,"finishing":11,"stamina":15,"aggression":16,"composure":15,"positioning":13}' WHERE id = 1331; -- COD Chancel Mbemba
UPDATE player SET attributes = '{"pace":16,"shooting":7,"passing":12,"tackling":14,"heading":14,"finishing":5,"stamina":11,"aggression":15,"composure":15,"positioning":10}' WHERE id = 1332; -- COD Axel Tuanzebe
UPDATE player SET attributes = '{"pace":16,"shooting":10,"passing":14,"tackling":16,"heading":10,"finishing":9,"stamina":15,"aggression":15,"composure":16,"positioning":14}' WHERE id = 1333; -- COD Aaron Wan-Bissaka
UPDATE player SET attributes = '{"pace":16,"shooting":12,"passing":15,"tackling":15,"heading":13,"finishing":10,"stamina":16,"aggression":15,"composure":15,"positioning":13}' WHERE id = 1334; -- COD Arthur Masuaku
UPDATE player SET attributes = '{"pace":14,"shooting":13,"passing":13,"tackling":14,"heading":13,"finishing":11,"stamina":16,"aggression":14,"composure":13,"positioning":11}' WHERE id = 1335; -- COD Edo Kayembe
UPDATE player SET attributes = '{"pace":13,"shooting":11,"passing":13,"tackling":13,"heading":14,"finishing":11,"stamina":18,"aggression":14,"composure":14,"positioning":12}' WHERE id = 1336; -- COD Charles Pickel
UPDATE player SET attributes = '{"pace":13,"shooting":8,"passing":11,"tackling":14,"heading":13,"finishing":6,"stamina":13,"aggression":16,"composure":12,"positioning":8}' WHERE id = 1338; -- COD Ngal'ayel Mukau
UPDATE player SET attributes = '{"pace":17,"shooting":16,"passing":14,"tackling":5,"heading":13,"finishing":16,"stamina":16,"aggression":13,"composure":15,"positioning":16}' WHERE id = 1340; -- COD Yoane Wissa
UPDATE player SET attributes = '{"pace":15,"shooting":15,"passing":13,"tackling":6,"heading":15,"finishing":15,"stamina":12,"aggression":8,"composure":13,"positioning":16}' WHERE id = 1341; -- COD Cédric Bakambu
UPDATE player SET attributes = '{"pace":18,"shooting":14,"passing":13,"tackling":5,"heading":11,"finishing":15,"stamina":16,"aggression":12,"composure":14,"positioning":15}' WHERE id = 1343; -- COD Meschack Elia
UPDATE player SET attributes = '{"stamina":16,"aggression":10,"composure":10,"positioning":10}' WHERE id = 1225; -- CPV Márcio Rosa
UPDATE player SET attributes = '{"pace":14,"shooting":6,"passing":13,"tackling":14,"heading":13,"finishing":5,"stamina":16,"aggression":15,"composure":14,"positioning":12}' WHERE id = 1226; -- CPV Steven Moreira
UPDATE player SET attributes = '{"pace":15,"shooting":9,"passing":12,"tackling":12,"heading":9,"finishing":10,"stamina":15,"aggression":11,"composure":12,"positioning":13}' WHERE id = 1227; -- CPV Wagner Pina
UPDATE player SET attributes = '{"pace":10,"shooting":6,"passing":9,"tackling":13,"heading":13,"finishing":5,"stamina":14,"aggression":15,"composure":10,"positioning":9}' WHERE id = 1228; -- CPV Roberto Lopes
UPDATE player SET attributes = '{"pace":14,"shooting":16,"passing":13,"tackling":5,"heading":16,"finishing":16,"stamina":15,"aggression":12,"composure":15,"positioning":16}' WHERE id = 1229; -- CPV Sidny Cabral
UPDATE player SET attributes = '{"pace":15,"shooting":12,"passing":13,"tackling":13,"heading":12,"finishing":10,"stamina":15,"aggression":13,"composure":13,"positioning":13}' WHERE id = 1230; -- CPV Jorginho Soares
UPDATE player SET attributes = '{"pace":14,"shooting":10,"passing":12,"tackling":7,"heading":9,"finishing":10,"stamina":7,"aggression":9,"composure":13,"positioning":10}' WHERE id = 1231; -- CPV Telmo Arcanjo
UPDATE player SET attributes = '{"pace":11,"shooting":7,"passing":10,"tackling":15,"heading":13,"finishing":6,"stamina":14,"aggression":17,"composure":14,"positioning":8}' WHERE id = 1232; -- CPV Laros Duarte
UPDATE player SET attributes = '{"pace":11,"shooting":7,"passing":10,"tackling":15,"heading":13,"finishing":6,"stamina":14,"aggression":17,"composure":14,"positioning":8}' WHERE id = 1233; -- CPV Deroy Duarte
UPDATE player SET attributes = '{"pace":13,"shooting":14,"passing":15,"tackling":15,"heading":11,"finishing":13,"stamina":15,"aggression":15,"composure":15,"positioning":14}' WHERE id = 1234; -- CPV João Paulo
UPDATE player SET attributes = '{"pace":18,"shooting":12,"passing":15,"tackling":16,"heading":14,"finishing":9,"stamina":16,"aggression":15,"composure":16,"positioning":15}' WHERE id = 1235; -- CPV Ryan Mendes
UPDATE player SET attributes = '{"pace":15,"shooting":13,"passing":15,"tackling":14,"heading":12,"finishing":12,"stamina":15,"aggression":13,"composure":15,"positioning":13}' WHERE id = 1236; -- CPV Garry Rodrigues
UPDATE player SET attributes = '{"pace":14,"shooting":16,"passing":13,"tackling":5,"heading":16,"finishing":16,"stamina":15,"aggression":12,"composure":15,"positioning":16}' WHERE id = 1237; -- CPV Jovane Cabral
UPDATE player SET attributes = '{"pace":17,"shooting":10,"passing":14,"tackling":16,"heading":11,"finishing":9,"stamina":16,"aggression":15,"composure":16,"positioning":14}' WHERE id = 1238; -- CPV Dailon Livramento
UPDATE player SET attributes = '{"pace":16,"shooting":9,"passing":12,"tackling":13,"heading":12,"finishing":8,"stamina":15,"aggression":14,"composure":13,"positioning":11}' WHERE id = 1257; -- CUW Shurandy Sambo
UPDATE player SET attributes = '{"pace":14,"shooting":8,"passing":12,"tackling":14,"heading":15,"finishing":7,"stamina":14,"aggression":14,"composure":13,"positioning":6}' WHERE id = 1258; -- CUW Armando Obispo
UPDATE player SET attributes = '{"pace":17,"shooting":9,"passing":12,"tackling":13,"heading":12,"finishing":9,"stamina":15,"aggression":15,"composure":13,"positioning":12}' WHERE id = 1259; -- CUW Sherel Floranus
UPDATE player SET attributes = '{"pace":13,"shooting":14,"passing":15,"tackling":15,"heading":14,"finishing":13,"stamina":13,"aggression":15,"composure":16,"positioning":13}' WHERE id = 1260; -- CUW Riechedly Bazoer
UPDATE player SET attributes = '{"pace":15,"shooting":13,"passing":14,"tackling":12,"heading":11,"finishing":13,"stamina":14,"aggression":13,"composure":14,"positioning":14}' WHERE id = 1261; -- CUW Tahith Chong
UPDATE player SET attributes = '{"pace":15,"shooting":14,"passing":14,"tackling":13,"heading":12,"finishing":12,"stamina":15,"aggression":17,"composure":13,"positioning":14}' WHERE id = 1262; -- CUW Juninho Bacuna
UPDATE player SET attributes = '{"pace":15,"shooting":13,"passing":13,"tackling":14,"heading":12,"finishing":12,"stamina":15,"aggression":14,"composure":13,"positioning":12}' WHERE id = 1263; -- CUW Leandro Bacuna
UPDATE player SET attributes = '{"pace":13,"shooting":9,"passing":12,"tackling":13,"heading":12,"finishing":8,"stamina":15,"aggression":14,"composure":13,"positioning":10}' WHERE id = 1264; -- CUW Godfried Roemeratoe
UPDATE player SET attributes = '{"pace":17,"shooting":12,"passing":12,"tackling":6,"heading":11,"finishing":13,"stamina":12,"aggression":10,"composure":13,"positioning":12}' WHERE id = 1267; -- CUW Sontje Hansen
UPDATE player SET attributes = '{"handling":15,"reflexes":15,"aerial_ability":15,"stamina":6,"aggression":6,"composure":12,"positioning":1}' WHERE id = 1299; -- CZE Matej Kovar
UPDATE player SET attributes = '{"handling":13,"reflexes":13,"aerial_ability":14,"stamina":4,"aggression":4,"composure":7,"positioning":1}' WHERE id = 1300; -- CZE Lukas Hornicek
UPDATE player SET attributes = '{"pace":13,"shooting":11,"passing":14,"tackling":16,"heading":14,"finishing":10,"stamina":17,"aggression":17,"composure":14,"positioning":14}' WHERE id = 1301; -- CZE Vladimír Coufal
UPDATE player SET attributes = '{"pace":16,"shooting":12,"passing":14,"tackling":14,"heading":13,"finishing":10,"stamina":15,"aggression":15,"composure":13,"positioning":13}' WHERE id = 1302; -- CZE David Jurásek
UPDATE player SET attributes = '{"pace":15,"shooting":12,"passing":14,"tackling":15,"heading":15,"finishing":10,"stamina":15,"aggression":16,"composure":15,"positioning":14}' WHERE id = 1303; -- CZE Tomás Holes
UPDATE player SET attributes = '{"pace":15,"shooting":8,"passing":11,"tackling":15,"heading":15,"finishing":7,"stamina":13,"aggression":14,"composure":13,"positioning":10}' WHERE id = 1304; -- CZE Martin Vitík
UPDATE player SET attributes = '{"pace":10,"shooting":14,"passing":14,"tackling":16,"heading":16,"finishing":14,"stamina":17,"aggression":16,"composure":15,"positioning":15}' WHERE id = 1305; -- CZE Tomás Soucek
UPDATE player SET attributes = '{"pace":14,"shooting":14,"passing":15,"tackling":8,"heading":11,"finishing":15,"stamina":14,"aggression":12,"composure":15,"positioning":16}' WHERE id = 1306; -- CZE Pavel Sulc
UPDATE player SET attributes = '{"pace":15,"shooting":15,"passing":15,"tackling":13,"heading":13,"finishing":14,"stamina":17,"aggression":15,"composure":15,"positioning":15}' WHERE id = 1307; -- CZE Lukás Provod
UPDATE player SET attributes = '{"pace":14,"shooting":14,"passing":15,"tackling":14,"heading":12,"finishing":13,"stamina":16,"aggression":15,"composure":15,"positioning":14}' WHERE id = 1308; -- CZE Pavel Bucha
UPDATE player SET attributes = '{"pace":11,"shooting":13,"passing":15,"tackling":14,"heading":13,"finishing":12,"stamina":17,"aggression":16,"composure":14,"positioning":13}' WHERE id = 1309; -- CZE Michal Sadílek
UPDATE player SET attributes = '{"pace":15,"shooting":16,"passing":14,"tackling":6,"heading":17,"finishing":17,"stamina":14,"aggression":13,"composure":17,"positioning":17}' WHERE id = 1310; -- CZE Patrik Schick
UPDATE player SET attributes = '{"pace":15,"shooting":13,"passing":14,"tackling":6,"heading":10,"finishing":13,"stamina":13,"aggression":10,"composure":15,"positioning":14}' WHERE id = 1311; -- CZE Adam Karabec
UPDATE player SET attributes = '{"pace":15,"shooting":14,"passing":11,"tackling":5,"heading":16,"finishing":15,"stamina":15,"aggression":14,"composure":14,"positioning":15}' WHERE id = 1312; -- CZE Mojmír Chytil
UPDATE player SET attributes = '{"pace":10,"shooting":15,"passing":12,"tackling":5,"heading":17,"finishing":15,"stamina":14,"aggression":18,"composure":14,"positioning":16}' WHERE id = 1313; -- CZE Tomás Chorý
UPDATE player SET attributes = '{"handling":13,"reflexes":13,"aerial_ability":13,"stamina":5,"aggression":6,"composure":11,"positioning":2}' WHERE id = 1239; -- HAI Johny Placide
UPDATE player SET attributes = '{"pace":15,"shooting":9,"passing":13,"tackling":13,"heading":12,"finishing":8,"stamina":15,"aggression":14,"composure":13,"positioning":13}' WHERE id = 1241; -- HAI Carlens Arcus
UPDATE player SET attributes = '{"pace":12,"shooting":8,"passing":12,"tackling":15,"heading":14,"finishing":6,"stamina":15,"aggression":14,"composure":13,"positioning":11}' WHERE id = 1242; -- HAI Jean-Kévin Duverne
UPDATE player SET attributes = '{"pace":13,"shooting":7,"passing":12,"tackling":15,"heading":14,"finishing":6,"stamina":13,"aggression":14,"composure":14,"positioning":7}' WHERE id = 1243; -- HAI Hannes Delcroix
UPDATE player SET attributes = '{"pace":14,"shooting":10,"passing":13,"tackling":14,"heading":13,"finishing":8,"stamina":15,"aggression":15,"composure":14,"positioning":13}' WHERE id = 1245; -- HAI Danley Jean Jacques
UPDATE player SET attributes = '{"pace":16,"shooting":13,"passing":15,"tackling":14,"heading":12,"finishing":12,"stamina":16,"aggression":14,"composure":15,"positioning":15}' WHERE id = 1246; -- HAI Jean-Ricner Bellegarde
UPDATE player SET attributes = '{"pace":11,"shooting":7,"passing":9,"tackling":12,"heading":12,"finishing":7,"stamina":10,"aggression":13,"composure":10,"positioning":6}' WHERE id = 1248; -- HAI Leverton Pierre
UPDATE player SET attributes = '{"pace":11,"shooting":7,"passing":9,"tackling":12,"heading":12,"finishing":7,"stamina":10,"aggression":13,"composure":10,"positioning":6}' WHERE id = 1249; -- HAI Woodensky Pierre
UPDATE player SET attributes = '{"pace":15,"shooting":14,"passing":10,"tackling":4,"heading":13,"finishing":14,"stamina":9,"aggression":8,"composure":11,"positioning":12}' WHERE id = 1251; -- HAI Duckens Nazon
UPDATE player SET attributes = '{"pace":12,"shooting":12,"passing":9,"tackling":5,"heading":11,"finishing":12,"stamina":11,"aggression":6,"composure":11,"positioning":12}' WHERE id = 1252; -- HAI Frantzdy Pierrot
UPDATE player SET attributes = '{"pace":16,"shooting":12,"passing":12,"tackling":7,"heading":8,"finishing":13,"stamina":14,"aggression":13,"composure":13,"positioning":13}' WHERE id = 1253; -- HAI Derrick Etienne Jr.
UPDATE player SET attributes = '{"pace":16,"shooting":16,"passing":15,"tackling":8,"heading":15,"finishing":17,"stamina":16,"aggression":9,"composure":17,"positioning":17}' WHERE id = 811; -- IRN Mehdi Taremi
UPDATE player SET attributes = '{"handling":14,"reflexes":14,"aerial_ability":14,"stamina":4,"aggression":5,"composure":7,"positioning":2}' WHERE id = 812; -- IRN Amir Abedzadeh
UPDATE player SET attributes = '{"pace":14,"shooting":13,"passing":14,"tackling":14,"heading":13,"finishing":11,"stamina":14,"aggression":14,"composure":14,"positioning":14}' WHERE id = 813; -- IRN Ehsan Haji Safi
UPDATE player SET attributes = '{"pace":17,"shooting":6,"passing":11,"tackling":13,"heading":11,"finishing":5,"stamina":15,"aggression":12,"composure":11,"positioning":11}' WHERE id = 814; -- IRN Sadegh Moharrami
UPDATE player SET attributes = '{"pace":14,"shooting":13,"passing":13,"tackling":11,"heading":7,"finishing":13,"stamina":14,"aggression":12,"composure":14,"positioning":13}' WHERE id = 815; -- IRN Ali Gholizadeh
UPDATE player SET attributes = '{"pace":12,"shooting":6,"passing":9,"tackling":14,"heading":14,"finishing":4,"stamina":15,"aggression":16,"composure":13,"positioning":6}' WHERE id = 816; -- IRN Majid Hosseini
UPDATE player SET attributes = '{"pace":17,"shooting":13,"passing":11,"tackling":10,"heading":14,"finishing":13,"stamina":16,"aggression":15,"composure":12,"positioning":12}' WHERE id = 817; -- IRN Allahyar Sayyadmanesh
UPDATE player SET attributes = '{"pace":12,"shooting":12,"passing":13,"tackling":12,"heading":14,"finishing":12,"stamina":14,"aggression":12,"composure":13,"positioning":13}' WHERE id = 818; -- IRN Ali Karimi
UPDATE player SET attributes = '{"pace":14,"shooting":13,"passing":13,"tackling":12,"heading":12,"finishing":12,"stamina":15,"aggression":15,"composure":12,"positioning":11}' WHERE id = 819; -- IRN Saeid Mehri
UPDATE player SET attributes = '{"pace":14,"shooting":13,"passing":14,"tackling":13,"heading":12,"finishing":13,"stamina":14,"aggression":12,"composure":14,"positioning":13}' WHERE id = 908; -- IRQ Kevin Yakob
UPDATE player SET attributes = '{"pace":16,"shooting":13,"passing":9,"tackling":3,"heading":12,"finishing":14,"stamina":14,"aggression":13,"composure":13,"positioning":13}' WHERE id = 909; -- IRQ Ali Al Hamadi
UPDATE player SET attributes = '{"pace":16,"shooting":12,"passing":11,"tackling":6,"heading":8,"finishing":13,"stamina":14,"aggression":11,"composure":12,"positioning":13}' WHERE id = 910; -- IRQ Danilo Al Saed
UPDATE player SET attributes = '{"pace":14,"shooting":11,"passing":13,"tackling":12,"heading":9,"finishing":11,"stamina":17,"aggression":14,"composure":13,"positioning":12}' WHERE id = 911; -- IRQ Amir Al-Ammari
UPDATE player SET attributes = '{"pace":15,"shooting":12,"passing":11,"tackling":8,"heading":6,"finishing":12,"stamina":13,"aggression":8,"composure":10,"positioning":12}' WHERE id = 912; -- IRQ Youssef Amyn
UPDATE player SET attributes = '{"pace":14,"shooting":12,"passing":12,"tackling":11,"heading":9,"finishing":12,"stamina":12,"aggression":11,"composure":14,"positioning":13}' WHERE id = 913; -- IRQ Zidane Iqbal
UPDATE player SET attributes = '{"pace":15,"shooting":7,"passing":10,"tackling":12,"heading":9,"finishing":5,"stamina":14,"aggression":12,"composure":11,"positioning":9}' WHERE id = 914; -- IRQ Hussein Ali
UPDATE player SET attributes = '{"pace":15,"shooting":9,"passing":10,"tackling":13,"heading":10,"finishing":8,"stamina":13,"aggression":15,"composure":11,"positioning":10}' WHERE id = 915; -- IRQ Mohamed Al-Taay
UPDATE player SET attributes = '{"pace":15,"shooting":10,"passing":10,"tackling":4,"heading":5,"finishing":11,"stamina":7,"aggression":8,"composure":12,"positioning":10}' WHERE id = 916; -- IRQ Montader Madjed
UPDATE player SET attributes = '{"pace":13,"shooting":9,"passing":11,"tackling":9,"heading":10,"finishing":8,"stamina":12,"aggression":11,"composure":11,"positioning":9}' WHERE id = 917; -- IRQ Alexander Aoraha
UPDATE player SET attributes = '{"pace":13,"shooting":12,"passing":13,"tackling":13,"heading":11,"finishing":12,"stamina":16,"aggression":13,"composure":14,"positioning":13}' WHERE id = 1204; -- IRQ Aymen Hussein
UPDATE player SET attributes = '{"pace":12,"shooting":6,"passing":7,"tackling":12,"heading":12,"finishing":6,"stamina":12,"aggression":14,"composure":10,"positioning":6}' WHERE id = 1316; -- JOR Yazan Al-Arab
UPDATE player SET attributes = '{"pace":14,"shooting":11,"passing":12,"tackling":11,"heading":10,"finishing":10,"stamina":11,"aggression":12,"composure":10,"positioning":11}' WHERE id = 1318; -- JOR Saleem Obaid
UPDATE player SET attributes = '{"pace":18,"shooting":12,"passing":15,"tackling":16,"heading":14,"finishing":9,"stamina":16,"aggression":15,"composure":16,"positioning":15}' WHERE id = 1191; -- QAT Lucas Mendes
UPDATE player SET attributes = '{"pace":17,"shooting":13,"passing":15,"tackling":14,"heading":12,"finishing":13,"stamina":16,"aggression":15,"composure":15,"positioning":15}' WHERE id = 1197; -- QAT Edmílson Junior
UPDATE player SET attributes = '{"pace":13,"shooting":11,"passing":13,"tackling":12,"heading":8,"finishing":10,"stamina":16,"aggression":13,"composure":15,"positioning":11}' WHERE id = 1199; -- QAT Almoez Ali
UPDATE player SET attributes = '{"pace":11,"shooting":11,"passing":10,"tackling":2,"heading":2,"finishing":1,"stamina":6,"aggression":5,"composure":9,"positioning":1}' WHERE id = 1202; -- QAT Niall Mason
UPDATE player SET attributes = '{"stamina":16,"aggression":11,"composure":16,"positioning":16}' WHERE id = 1209; -- RSA Ronwen Williams
UPDATE player SET attributes = '{"pace":13,"shooting":12,"passing":12,"tackling":13,"heading":13,"finishing":11,"stamina":14,"aggression":15,"composure":13,"positioning":13}' WHERE id = 1217; -- RSA Yaya Sithole
UPDATE player SET attributes = '{"pace":15,"shooting":10,"passing":14,"tackling":16,"heading":13,"finishing":10,"stamina":16,"aggression":16,"composure":15,"positioning":13}' WHERE id = 1219; -- RSA Jayden Adams
UPDATE player SET attributes = '{"pace":16,"shooting":14,"passing":12,"tackling":7,"heading":14,"finishing":15,"stamina":14,"aggression":13,"composure":13,"positioning":15}' WHERE id = 1220; -- RSA Lyle Foster
UPDATE player SET attributes = '{"pace":16,"shooting":13,"passing":12,"tackling":11,"heading":13,"finishing":14,"stamina":15,"aggression":10,"composure":13,"positioning":14}' WHERE id = 1221; -- RSA Bongokuhle Hlongwane
UPDATE player SET attributes = '{"handling":13,"reflexes":13,"aerial_ability":13,"stamina":6,"aggression":5,"composure":10,"positioning":3}' WHERE id = 1284; -- SWE Kristoffer Nordfeldt
UPDATE player SET attributes = '{"handling":13,"reflexes":13,"aerial_ability":13,"stamina":7,"aggression":7,"composure":6,"positioning":3}' WHERE id = 1285; -- SWE Noel Törnqvist
UPDATE player SET attributes = '{"pace":10,"shooting":10,"passing":15,"tackling":16,"heading":15,"finishing":8,"stamina":14,"aggression":15,"composure":17,"positioning":10}' WHERE id = 1286; -- SWE Victor Lindelöf
UPDATE player SET attributes = '{"pace":15,"shooting":6,"passing":11,"tackling":15,"heading":15,"finishing":5,"stamina":15,"aggression":15,"composure":13,"positioning":6}' WHERE id = 1287; -- SWE Carl Starfelt
UPDATE player SET attributes = '{"pace":17,"shooting":13,"passing":14,"tackling":14,"heading":10,"finishing":12,"stamina":15,"aggression":15,"composure":13,"positioning":14}' WHERE id = 1288; -- SWE Gabriel Gudmundsson
UPDATE player SET attributes = '{"pace":15,"shooting":10,"passing":14,"tackling":14,"heading":9,"finishing":9,"stamina":15,"aggression":13,"composure":14,"positioning":13}' WHERE id = 1289; -- SWE Daniel Svensson
UPDATE player SET attributes = '{"pace":16,"shooting":14,"passing":15,"tackling":13,"heading":6,"finishing":13,"stamina":15,"aggression":13,"composure":14,"positioning":14}' WHERE id = 1290; -- SWE Mattias Svanberg
UPDATE player SET attributes = '{"pace":15,"shooting":13,"passing":13,"tackling":13,"heading":11,"finishing":12,"stamina":17,"aggression":15,"composure":16,"positioning":13}' WHERE id = 1291; -- SWE Hugo Larsson
UPDATE player SET attributes = '{"pace":14,"shooting":10,"passing":13,"tackling":12,"heading":10,"finishing":11,"stamina":14,"aggression":11,"composure":15,"positioning":13}' WHERE id = 1292; -- SWE Lucas Bergvall
UPDATE player SET attributes = '{"pace":13,"shooting":10,"passing":13,"tackling":11,"heading":8,"finishing":10,"stamina":12,"aggression":13,"composure":14,"positioning":12}' WHERE id = 1293; -- SWE Yasin Ayari
UPDATE player SET attributes = '{"pace":13,"shooting":11,"passing":13,"tackling":14,"heading":12,"finishing":10,"stamina":18,"aggression":15,"composure":14,"positioning":11}' WHERE id = 1294; -- SWE Jesper Karlström
UPDATE player SET attributes = '{"pace":18,"shooting":17,"passing":13,"tackling":7,"heading":16,"finishing":17,"stamina":19,"aggression":17,"composure":16,"positioning":17}' WHERE id = 1295; -- SWE Viktor Gyökeres
UPDATE player SET attributes = '{"pace":17,"shooting":14,"passing":14,"tackling":8,"heading":13,"finishing":14,"stamina":15,"aggression":11,"composure":15,"positioning":15}' WHERE id = 1296; -- SWE Anthony Elanga
UPDATE player SET attributes = '{"pace":15,"shooting":14,"passing":13,"tackling":6,"heading":5,"finishing":14,"stamina":13,"aggression":10,"composure":14,"positioning":15}' WHERE id = 1297; -- SWE Roony Bardghji
UPDATE player SET attributes = '{"pace":14,"shooting":15,"passing":11,"tackling":6,"heading":16,"finishing":15,"stamina":14,"aggression":13,"composure":15,"positioning":15}' WHERE id = 1298; -- SWE Gustaf Nilsson
UPDATE player SET attributes = '{"pace":14,"shooting":8,"passing":11,"tackling":15,"heading":14,"finishing":7,"stamina":10,"aggression":15,"composure":14,"positioning":9}' WHERE id = 893; -- UZB Abdukodir Khusanov
UPDATE player SET attributes = '{"pace":15,"shooting":14,"passing":13,"tackling":7,"heading":14,"finishing":14,"stamina":13,"aggression":12,"composure":14,"positioning":14}' WHERE id = 894; -- UZB Eldor Shomurodov
UPDATE player SET attributes = '{"pace":14,"shooting":13,"passing":13,"tackling":14,"heading":12,"finishing":12,"stamina":15,"aggression":14,"composure":14,"positioning":14}' WHERE id = 895; -- UZB Otabek Shukurov
UPDATE player SET attributes = '{"pace":13,"shooting":6,"passing":10,"tackling":13,"heading":11,"finishing":6,"stamina":13,"aggression":13,"composure":11,"positioning":5}' WHERE id = 896; -- UZB Khusniddin Alikulov
