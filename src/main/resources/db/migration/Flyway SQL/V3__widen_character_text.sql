ALTER TABLE characters
  MODIFY personality_traits     TEXT NOT NULL,
  MODIFY background             TEXT NOT NULL,
  MODIFY speaking_style         TEXT NOT NULL,
  MODIFY behaviour_instructions TEXT NOT NULL,
  MODIFY example_dialogue       TEXT NOT NULL,
  MODIFY system_prompt          TEXT NOT NULL;