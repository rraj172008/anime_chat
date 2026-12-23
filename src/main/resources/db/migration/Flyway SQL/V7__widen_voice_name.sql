-- Custom / library voice IDs are longer than the built-in voice names.
ALTER TABLE characters MODIFY COLUMN voice_name VARCHAR(120) NULL;
