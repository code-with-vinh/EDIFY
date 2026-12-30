ALTER TABLE avatar_items DROP CONSTRAINT IF EXISTS ck_avatar_items_category;
ALTER TABLE avatar_items ADD CONSTRAINT ck_avatar_items_category CHECK (
    category IN ('HAIR', 'FACE', 'SET', 'SHIRT', 'PANTS', 'SHOES', 'ACCESSORY', 'HAT', 'BACKGROUND', 'PET', 'HAND_ITEM')
);

ALTER TABLE user_avatar_equipment DROP CONSTRAINT IF EXISTS ck_user_avatar_equipment_category;
ALTER TABLE user_avatar_equipment ADD CONSTRAINT ck_user_avatar_equipment_category CHECK (
    category IN ('HAIR', 'FACE', 'SET', 'SHIRT', 'PANTS', 'SHOES', 'ACCESSORY', 'HAT', 'BACKGROUND', 'PET', 'HAND_ITEM')
);
