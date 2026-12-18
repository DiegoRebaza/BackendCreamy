--liquibase formatted sql

--changeset creamy:003 comment:Ocho artículos nuevos para el blog (fotos de Unsplash, licencia libre)
INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Macarons: el arte de un bocado perfecto', 'Pequeños, coloridos y famosos por ser difíciles. Te contamos qué hace que un macaron tenga su "pie" y una tapa lisa.', 'Técnicas', '2026-12-12', 'Equipo Creamy', 4, '/images/blog/macarons.jpg', 'Macarons de colores apilados');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'El macaron es un merengue de almendra y azúcar flor que se hornea en dos tapas y se une con un relleno cremoso. Su encanto está en el contraste: una superficie lisa y crujiente por fuera, y un centro suave y un poco chicloso por dentro.'),
(@b, 1, 'El paso más delicado es el macaronage: mezclar la almendra con el merengue justo hasta que la masa caiga como una cinta. Si se mezcla poco, las tapas quedan con puntas; si se mezcla de más, se esparcen y pierden el característico "pie", ese borde con burbujitas que se forma al hornear.'),
(@b, 2, 'Antes de entrar al horno, las tapas reposan hasta formar una película seca. Ese reposo es el que permite que suban de forma pareja. Un consejo para disfrutarlos: sácalos del refrigerador unos 15 minutos antes de comerlos, así el relleno recupera toda su cremosidad.');

INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Del cacao a tu torta: el viaje del chocolate', 'Antes de convertirse en ganache, el chocolate fue una semilla dentro de un fruto tropical. Recorremos el camino del cacao.', 'Historia', '2026-12-05', 'Equipo Creamy', 5, '/images/blog/cacao.jpg', 'Frutos de cacao colgando de un árbol');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'El cacao crece en mazorcas que brotan directamente del tronco del árbol, en zonas tropicales cercanas a la línea del ecuador. Cada mazorca guarda entre 30 y 50 semillas envueltas en una pulpa blanca y dulce.'),
(@b, 1, 'Después de la cosecha, las semillas se fermentan durante varios días y luego se secan al sol. Ese proceso es el que desarrolla los aromas que reconocemos como "chocolate". Más tarde se tuestan, se descascaran y se muelen hasta obtener una pasta de cacao.'),
(@b, 2, 'De esa pasta salen el cacao en polvo y la manteca de cacao, y al combinarlos con azúcar nace el chocolate que usamos en pastelería. En nuestras tortas y brownies usamos chocolate semiamargo, porque su intensidad equilibra lo dulce del relleno.');

INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Cómo planificar la torta de tu matrimonio', 'Número de invitados, pisos, sabores y fechas: una guía práctica para encargar la torta de novios sin estrés.', 'Guías', '2026-11-28', 'Equipo Creamy', 5, '/images/blog/boda.jpg', 'Torta de novios blanca de cuatro pisos con flores y frutillas');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'Lo primero es tener una cifra aproximada de invitados. Con ese número se decide cuántos pisos necesita la torta: como referencia, una torta de dos pisos rinde para unas 30 personas y una de tres pisos para unas 50.'),
(@b, 1, 'Luego vienen los sabores. Cada piso puede tener un sabor distinto, lo que ayuda a que todos encuentren algo que les guste. Las combinaciones más pedidas son vainilla con frutos rojos, chocolate con manjar y la clásica tres leches.'),
(@b, 2, 'Por último, encarga con tiempo. Para tortas de varios pisos pedimos al menos dos semanas de anticipación, y en la sección de Encargos puedes adjuntar una foto de referencia y describir el diseño que imaginas. Así podemos confirmarte detalles y precio antes del gran día.');

INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Kuchen y tartas: la herencia dulce del sur de Chile', 'Los colonos alemanes trajeron sus recetas al sur y hoy el kuchen es parte de nuestra once. Conoce su historia.', 'Tradición', '2026-11-20', 'Equipo Creamy', 4, '/images/blog/tarta_manzana.jpg', 'Tarta de manzana con enrejado de masa');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'A mediados del siglo XIX llegaron al sur de Chile miles de colonos alemanes que se instalaron en zonas como Valdivia, Osorno y Puerto Varas. Con ellos llegaron sus costumbres, y una de las más queridas fue la de tomar café con kuchen por la tarde.'),
(@b, 1, '"Kuchen" significa simplemente "pastel" en alemán. Con el tiempo, las recetas se adaptaron a la fruta local: hoy encontramos kuchen de manzana, de murta, de frambuesa y de ruibarbo, cada uno con su propia base de masa y cobertura de migas o crema.'),
(@b, 2, 'Las tartas con enrejado de masa, como la de la foto, son primas cercanas del kuchen. Para que la masa quede dorada, se pinta con huevo antes de hornear, y para que no se humedezca, la fruta se cocina un poco antes de rellenar.');

INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Los cinco ingredientes que sostienen la pastelería', 'Harina, huevos, mantequilla, azúcar y leche: qué aporta cada uno y por qué las cantidades importan tanto.', 'Consejos', '2026-11-12', 'Equipo Creamy', 4, '/images/blog/ingredientes.jpg', 'Harina, huevo y mantequilla sobre un paño de cocina');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'La harina le da estructura a la masa: al mezclarse con líquido forma gluten, una red que atrapa el aire. Por eso en pastelería se mezcla lo justo, para que bizcochos y queques queden suaves y no gomosos.'),
(@b, 1, 'Los huevos unen los ingredientes y ayudan a que la masa suba. La mantequilla aporta sabor y una miga tierna, y el azúcar no solo endulza: también retiene humedad y dora la superficie al hornear.'),
(@b, 2, 'La leche hidrata y suaviza la mezcla. Como cada ingrediente cumple una función, en pastelería conviene pesar en lugar de medir con tazas: una diferencia de pocos gramos puede cambiar por completo la textura del resultado.');

INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Frutos rojos: la temporada más dulce del año', 'Diciembre trae frambuesas, frutillas y arándanos. Te contamos cómo elegirlos y por qué brillan en una torta.', 'Temporada', '2026-12-15', 'Equipo Creamy', 3, '/images/comida/naked_frambuesa.jpg', 'Torta con crema y frambuesas frescas');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'En Chile, la temporada de frutos rojos va de noviembre a marzo. Es el mejor momento para disfrutarlos: están más dulces, más aromáticos y a mejor precio que en el resto del año.'),
(@b, 1, 'Al elegirlos, busca frutos firmes, de color intenso y sin manchas blandas. Las frambuesas son las más delicadas: guárdalas sin lavar en el refrigerador y lávalas justo antes de usarlas, porque el agua las ablanda rápidamente.'),
(@b, 2, 'Su acidez es perfecta para equilibrar cremas y bizcochos dulces. Por eso esta temporada sumamos a la vitrina nuestra naked cake de frambuesa: bizcocho de vainilla, crema chantilly y frambuesas frescas por encima, sin cobertura que las esconda.');

INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Red velvet: la historia del pastel de terciopelo rojo', '¿Por qué es rojo? ¿Es chocolate o vainilla? Resolvemos las dudas sobre uno de los pasteles más fotogénicos.', 'Historia', '2026-11-05', 'Equipo Creamy', 3, '/images/comida/cupcake_red_velvet.jpg', 'Cupcake red velvet con frosting de queso crema');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'El red velvet nació en Estados Unidos a comienzos del siglo XX. Su nombre, "terciopelo rojo", viene de su miga muy fina y suave. Originalmente su tono rojizo era tenue y se debía a la reacción entre el cacao natural y el suero de leche.'),
(@b, 1, 'Hoy el color intenso se logra con colorante, y el sabor queda a medio camino: tiene un poco de cacao, pero no es un pastel de chocolate. Lo que realmente lo define es el contraste con su frosting de queso crema, levemente ácido.'),
(@b, 2, 'En Creamy lo preparamos en formato cupcake, con un remolino de frosting y migas de bizcocho rojo por encima. Es ideal para regalar o para acompañar un café de la tarde.');

INSERT INTO blogs (titulo, resumen, categoria, fecha, autor, minutos, imagen, alt) VALUES
('Un día en nuestra cocina', 'Desde las seis de la mañana hasta que se llena la vitrina: así es una jornada detrás del mostrador de Creamy.', 'Detrás de escena', '2026-10-30', 'Equipo Creamy', 4, '/images/blog/vitrina.jpg', 'Vitrina de pastelería con roles de canela y pasteles');
SET @b = LAST_INSERT_ID();
INSERT INTO blog_parrafos (blog_id, orden, texto) VALUES
(@b, 0, 'El día empieza temprano. Antes de abrir se hornean los bizcochos y las masas que necesitan enfriarse, y se preparan las cremas del día. Trabajamos en tandas pequeñas para que todo llegue fresco a la vitrina.'),
(@b, 1, 'A media mañana comienza el armado: rellenar, cubrir y decorar las tortas. En paralelo revisamos los encargos personalizados de la semana, porque cada uno tiene sus propios sabores, pisos y diseño.'),
(@b, 2, 'Por la tarde se preparan los despachos y se repone lo que se ha vendido. Cuando un producto se agota, lo verás marcado como "Agotado" en la tienda online, así sabes al instante qué queda disponible.');
