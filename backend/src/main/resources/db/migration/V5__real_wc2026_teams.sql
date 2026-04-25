-- V5__real_wc2026_teams.sql
-- Replace 9 placeholder/eliminated teams with the actual FIFA World Cup 2026 qualifiers
-- (final draw 5 Dec 2025 + playoff results 31 Mar 2026).
--
-- Teams are renamed IN PLACE so existing player FKs remain valid. Squads keep their
-- original Kaggle data — i.e. South Africa now fields the players that were seeded as
-- Nigeria. Cosmetically imperfect but lets the simulator run end-to-end with correct
-- team names, flags, and group assignments. A proper squad regeneration belongs in a
-- future seeder pass.

-- CAF: NGA → RSA  (South Africa, Group A)
UPDATE team SET name = 'South Africa', code = 'RSA', flag_emoji = '🇿🇦', rating = 68
 WHERE code = 'NGA';

-- CAF: CMR → CPV  (Cape Verde, Group H)
UPDATE team SET name = 'Cape Verde', code = 'CPV', flag_emoji = '🇨🇻', rating = 63
 WHERE code = 'CMR';

-- CONCACAF: JAM → HAI  (Haiti, Group C)
UPDATE team SET name = 'Haiti', code = 'HAI', flag_emoji = '🇭🇹', rating = 60
 WHERE code = 'JAM';

-- CONCACAF: CRC → CUW  (Curaçao, Group E)
UPDATE team SET name = 'Curaçao', code = 'CUW', flag_emoji = '🇨🇼', rating = 58
 WHERE code = 'CRC';

-- UEFA: ITA → BIH  (Bosnia & Herzegovina, Group B; won European Path A)
UPDATE team SET name = 'Bosnia & Herzegovina', code = 'BIH', flag_emoji = '🇧🇦', rating = 70
 WHERE code = 'ITA';

-- UEFA: DEN → SWE  (Sweden, Group F; won European Path B)
UPDATE team SET name = 'Sweden', code = 'SWE', flag_emoji = '🇸🇪', rating = 74
 WHERE code = 'DEN';

-- UEFA: POL → CZE  (Czechia, Group A; won European Path D)
UPDATE team SET name = 'Czechia', code = 'CZE', flag_emoji = '🇨🇿', rating = 70
 WHERE code = 'POL';

-- AFC: SRB → JOR  (Jordan, Group J)  -- moves a UEFA slot to AFC
UPDATE team SET name = 'Jordan', code = 'JOR', flag_emoji = '🇯🇴', confederation = 'AFC', rating = 64
 WHERE code = 'SRB';

-- CAF: HUN → COD  (DR Congo, Group K; won Intercontinental Path 1)
UPDATE team SET name = 'DR Congo', code = 'COD', flag_emoji = '🇨🇩', confederation = 'CAF', rating = 68
 WHERE code = 'HUN';

-- Cosmetic: rename to canonical short forms commonly used in the real draw
UPDATE team SET name = 'South Korea' WHERE code = 'KOR';
