-- Optional voice for each character (NULL = text only).
ALTER TABLE characters
    ADD COLUMN voice_name  VARCHAR(40)  NULL,
    ADD COLUMN voice_style VARCHAR(200) NULL;
