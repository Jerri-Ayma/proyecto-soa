CREATE TABLE clinica.recetas (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    consulta_id BIGINT NOT NULL UNIQUE REFERENCES clinica.consultas(id),
    medico VARCHAR(40) NOT NULL,
    emitida_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE clinica.receta_medicamentos (
    receta_id BIGINT NOT NULL REFERENCES clinica.recetas(id),
    posicion SMALLINT NOT NULL CHECK (posicion BETWEEN 1 AND 20),
    nombre VARCHAR(160) NOT NULL CHECK (btrim(nombre) <> ''),
    dosis VARCHAR(120) NOT NULL CHECK (btrim(dosis) <> ''),
    frecuencia VARCHAR(120) NOT NULL CHECK (btrim(frecuencia) <> ''),
    duracion VARCHAR(120) NOT NULL CHECK (btrim(duracion) <> ''),
    PRIMARY KEY (receta_id, posicion)
);
