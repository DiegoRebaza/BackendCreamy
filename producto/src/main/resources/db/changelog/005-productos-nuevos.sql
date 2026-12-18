--liquibase formatted sql

--changeset creamy:005 comment:Productos nuevos con fotos de Unsplash (licencia libre)
INSERT INTO productos (nombre, descripcion, detalle, precio, precio_original, descuento, imagen, alt, categoria, tag, personalizado, stock) VALUES
('Naked cake de frambuesa', 'Bizcocho de vainilla en capas con crema chantilly a la vista y frambuesas frescas por encima. Un clásico de temporada.', 'Ingredientes: Harina de trigo, huevos, azúcar, mantequilla, leche, crema para batir, frambuesas y esencia de vainilla.', 5490, 5490, 0, '/images/comida/naked_frambuesa.jpg', 'naked cake con crema y frambuesas', 'Tortas', 'Nuevo', FALSE, 15),
('Cupcake red velvet', 'Cupcake de terciopelo rojo con un toque de cacao, cubierto con frosting de queso crema y migas de bizcocho.', 'Ingredientes: Harina de trigo, huevos, azúcar, cacao, suero de leche, mantequilla, queso crema, colorante y vainilla.', 1990, 1990, 0, '/images/comida/cupcake_red_velvet.jpg', 'cupcake red velvet con frosting', 'Cupcakes', 'Nuevo', FALSE, 30);
