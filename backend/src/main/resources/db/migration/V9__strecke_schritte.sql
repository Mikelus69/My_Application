ALTER TABLE sport_types ADD COLUMN tracks_route BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE sport_types ADD COLUMN counts_steps BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE sport_types SET tracks_route = TRUE, counts_steps = TRUE
WHERE code IN ('WALKING', 'RUNNING', 'HIKING', 'GOLFING');

UPDATE sport_types SET tracks_route = TRUE
WHERE code IN ('CYCLING', 'HORSE_RIDING', 'ROWING', 'SKIING');

ALTER TABLE activities ADD COLUMN distance_m INT;
ALTER TABLE activities ADD COLUMN steps INT;

CREATE TABLE activity_routes (
    activity_id BIGINT PRIMARY KEY REFERENCES activities (id) ON DELETE CASCADE,
    segments    TEXT   NOT NULL
);

INSERT INTO achievements (code, name, description, emoji, requirement, threshold, sport_code) VALUES
    ('DISTANCE_10',  'Unterwegs',               '10 km mit aufgezeichneter Strecke',  '🗺️', 'TOTAL_DISTANCE_KM', 10,     NULL),
    ('DISTANCE_100', 'Hundert Kilometer',       '100 km mit aufgezeichneter Strecke', '🛣️', 'TOTAL_DISTANCE_KM', 100,    NULL),
    ('STEPS_10000',  'Zehntausend Schritte',    '10.000 Schritte gezählt',            '👟', 'TOTAL_STEPS',       10000,  NULL),
    ('STEPS_100000', 'Hunderttausend Schritte', '100.000 Schritte gezählt',           '🦶', 'TOTAL_STEPS',       100000, NULL);
