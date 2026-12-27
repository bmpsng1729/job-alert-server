-- Goes up by one at each sign-out. A login made with an older number no longer works.
ALTER TABLE users ADD COLUMN session_version INT NOT NULL DEFAULT 0;
