ALTER TABLE characters MODIFY image_filename VARCHAR(500) NULL;

UPDATE characters SET image_filename = NULL
WHERE image_filename IS NOT NULL AND image_filename NOT LIKE 'https://%';