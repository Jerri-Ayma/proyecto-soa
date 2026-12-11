CREATE FUNCTION farmacia.clave_medicamento(text) RETURNS text
LANGUAGE SQL IMMUTABLE STRICT
AS $$ SELECT lower(btrim(regexp_replace($1, '[[:space:]]+', ' ', 'g'))); $$;

CREATE TABLE farmacia.productos (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(160) NOT NULL,
    nombre_clave TEXT GENERATED ALWAYS AS (farmacia.clave_medicamento(nombre)) STORED UNIQUE,
    stock INTEGER NOT NULL CHECK (stock BETWEEN 0 AND 1000000),
    CHECK (nombre_clave <> '')
);

CREATE TABLE farmacia.entradas (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    producto_id BIGINT NOT NULL REFERENCES farmacia.productos(id),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    usuario VARCHAR(40) NOT NULL,
    registrada_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE farmacia.dispensaciones (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    receta_id BIGINT NOT NULL UNIQUE REFERENCES clinica.recetas(id),
    usuario VARCHAR(40) NOT NULL,
    entregada_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE farmacia.dispensacion_medicamentos (
    dispensacion_id BIGINT NOT NULL REFERENCES farmacia.dispensaciones(id),
    posicion SMALLINT NOT NULL CHECK (posicion BETWEEN 1 AND 20),
    producto_id BIGINT NOT NULL REFERENCES farmacia.productos(id),
    cantidad INTEGER NOT NULL CHECK (cantidad BETWEEN 1 AND 9999),
    PRIMARY KEY (dispensacion_id, posicion)
);
