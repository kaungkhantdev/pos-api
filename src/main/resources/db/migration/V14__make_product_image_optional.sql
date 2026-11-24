-- A menu item can be created without a photo (Add Menu Item: "Upload item photo" is optional).

ALTER TABLE products
    MODIFY COLUMN image_url TEXT NULL COMMENT 'URL from the image upload; NULL = no photo';
