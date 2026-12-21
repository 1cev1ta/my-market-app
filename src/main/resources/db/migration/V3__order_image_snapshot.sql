ALTER TABLE order_lines ADD COLUMN image_path VARCHAR(255);

UPDATE order_lines
SET image_path = (SELECT p.image_path FROM products p WHERE p.id = order_lines.product_id);

ALTER TABLE order_lines ALTER COLUMN image_path SET NOT NULL;
