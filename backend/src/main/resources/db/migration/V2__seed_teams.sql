-- 48 qualified teams for FIFA World Cup 2026
-- Ratings are initial estimates, recomputed from player squads in Plan 3.

-- CONCACAF (6, includes 3 hosts)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('United States', 'USA', '🇺🇸', 'CONCACAF', 72.0),
  ('Canada',        'CAN', '🇨🇦', 'CONCACAF', 70.0),
  ('Mexico',        'MEX', '🇲🇽', 'CONCACAF', 74.0),
  ('Panama',        'PAN', '🇵🇦', 'CONCACAF', 65.0),
  ('Jamaica',       'JAM', '🇯🇲', 'CONCACAF', 63.0),
  ('Costa Rica',    'CRC', '🇨🇷', 'CONCACAF', 64.0);

-- CONMEBOL (6)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Brazil',    'BRA', '🇧🇷', 'CONMEBOL', 86.0),
  ('Argentina', 'ARG', '🇦🇷', 'CONMEBOL', 88.0),
  ('Uruguay',   'URU', '🇺🇾', 'CONMEBOL', 80.0),
  ('Colombia',  'COL', '🇨🇴', 'CONMEBOL', 79.0),
  ('Ecuador',   'ECU', '🇪🇨', 'CONMEBOL', 74.0),
  ('Paraguay',  'PAR', '🇵🇾', 'CONMEBOL', 70.0);

-- UEFA (16)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('France',         'FRA', '🇫🇷', 'UEFA', 87.0),
  ('Spain',          'ESP', '🇪🇸', 'UEFA', 86.0),
  ('England',        'ENG', '🇬🇧', 'UEFA', 85.0),
  ('Germany',        'GER', '🇩🇪', 'UEFA', 83.0),
  ('Portugal',       'POR', '🇵🇹', 'UEFA', 84.0),
  ('Netherlands',    'NED', '🇳🇱', 'UEFA', 82.0),
  ('Italy',          'ITA', '🇮🇹', 'UEFA', 80.0),
  ('Belgium',        'BEL', '🇧🇪', 'UEFA', 79.0),
  ('Croatia',        'CRO', '🇭🇷', 'UEFA', 78.0),
  ('Switzerland',    'SUI', '🇨🇭', 'UEFA', 75.0),
  ('Denmark',        'DEN', '🇩🇰', 'UEFA', 74.0),
  ('Austria',        'AUT', '🇦🇹', 'UEFA', 73.0),
  ('Poland',         'POL', '🇵🇱', 'UEFA', 72.0),
  ('Serbia',         'SRB', '🇷🇸', 'UEFA', 71.0),
  ('Scotland',       'SCO', '🏴󠁧󠁢󠁳󠁣󠁴󠁿', 'UEFA', 70.0),
  ('Norway',         'NOR', '🇳🇴', 'UEFA', 72.0);

-- AFC (8)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Japan',          'JPN', '🇯🇵', 'AFC', 76.0),
  ('Korea Republic', 'KOR', '🇰🇷', 'AFC', 75.0),
  ('Iran',           'IRN', '🇮🇷', 'AFC', 73.0),
  ('Australia',      'AUS', '🇦🇺', 'AFC', 71.0),
  ('Saudi Arabia',   'KSA', '🇸🇦', 'AFC', 68.0),
  ('Qatar',          'QAT', '🇶🇦', 'AFC', 66.0),
  ('Uzbekistan',     'UZB', '🇺🇿', 'AFC', 65.0),
  ('Iraq',           'IRQ', '🇮🇶', 'AFC', 64.0);

-- CAF (9)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Morocco',      'MAR', '🇲🇦', 'CAF', 76.0),
  ('Senegal',      'SEN', '🇸🇳', 'CAF', 74.0),
  ('Egypt',        'EGY', '🇪🇬', 'CAF', 73.0),
  ('Nigeria',      'NGA', '🇳🇬', 'CAF', 72.0),
  ('Algeria',      'ALG', '🇩🇿', 'CAF', 72.0),
  ('Tunisia',      'TUN', '🇹🇳', 'CAF', 70.0),
  ('Ivory Coast',  'CIV', '🇨🇮', 'CAF', 71.0),
  ('Ghana',        'GHA', '🇬🇭', 'CAF', 69.0),
  ('Cameroon',     'CMR', '🇨🇲', 'CAF', 69.0);

-- OFC (1) + remaining play-off slots filled via UEFA/AFC/CONCACAF (adjust totals above if spec updated).
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('New Zealand',  'NZL', '🇳🇿', 'OFC', 62.0);

-- Play-off winners (2) — placeholders using plausible qualifiers; revise when final draws are confirmed.
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Hungary',      'HUN', '🇭🇺', 'UEFA', 69.0),
  ('Türkiye',      'TUR', '🇹🇷', 'UEFA', 71.0);
