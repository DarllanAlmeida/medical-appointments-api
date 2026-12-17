-- Needed to compute "new patients" stats (e.g. patients registered today) on the dashboard.
ALTER TABLE patient ADD COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP;
