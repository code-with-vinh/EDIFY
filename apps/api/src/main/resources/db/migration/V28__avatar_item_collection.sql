ALTER TABLE avatar_items ADD COLUMN IF NOT EXISTS collection VARCHAR(30);

ALTER TABLE avatar_items DROP CONSTRAINT IF EXISTS ck_avatar_items_collection;
ALTER TABLE avatar_items ADD CONSTRAINT ck_avatar_items_collection CHECK (
    collection IS NULL OR collection IN ('WORLD_CUP')
);
