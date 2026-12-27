-- The address of the student's Google photo. NULL when Google sends none.
ALTER TABLE users ADD COLUMN photo_url VARCHAR(1000);
