ALTER TABLE user_profiles ADD COLUMN first_name VARCHAR(50);
ALTER TABLE user_profiles ADD COLUMN last_name VARCHAR(50);

UPDATE user_profiles
   SET first_name = split_part(full_name, ' ', 1),
       last_name  = CASE
                      WHEN position(' ' IN full_name) > 0
                      THEN substring(full_name FROM position(' ' IN full_name) + 1)
                      ELSE NULL
                    END
 WHERE full_name IS NOT NULL;

ALTER TABLE user_profiles DROP COLUMN full_name;
