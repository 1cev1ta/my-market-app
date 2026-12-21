INSERT INTO products (title, description, image_path, price)
SELECT 'Рюкзак', 'Лёгкий городской рюкзак с отделением для ноутбука', 'images/backpack.svg', 3500
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/backpack.svg');
INSERT INTO products (title, description, image_path, price)
SELECT 'Кружка', 'Керамическая кружка для чая и кофе', 'images/mug.svg', 650
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/mug.svg');
INSERT INTO products (title, description, image_path, price)
SELECT 'Наушники', 'Беспроводные наушники для музыки и звонков', 'images/headphones.svg', 4900
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/headphones.svg');
INSERT INTO products (title, description, image_path, price)
SELECT 'Блокнот', 'Блокнот в твёрдой обложке для заметок', 'images/notebook.svg', 450
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/notebook.svg');
INSERT INTO products (title, description, image_path, price)
SELECT 'Лампа', 'Настольная лампа для рабочего места', 'images/lamp.svg', 2400
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/lamp.svg');
INSERT INTO products (title, description, image_path, price)
SELECT 'Термос', 'Термос из нержавеющей стали для путешествий', 'images/thermos.svg', 1800
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/thermos.svg');
INSERT INTO products (title, description, image_path, price)
SELECT 'Часы', 'Настенные часы с тихим механизмом', 'images/clock.svg', 1500
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/clock.svg');
INSERT INTO products (title, description, image_path, price)
SELECT 'Мяч', 'Футбольный мяч для тренировок и игр', 'images/ball.svg', 1200
WHERE NOT EXISTS (SELECT 1 FROM products WHERE image_path = 'images/ball.svg');
