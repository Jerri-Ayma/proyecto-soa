CREATE TABLE caja.tarifas (
    especialidad_id BIGINT PRIMARY KEY REFERENCES citas.especialidades(id),
    importe NUMERIC(10, 2) NOT NULL CHECK (importe > 0)
);

-- Tarifas ficticias en soles para el entorno de demostración.
INSERT INTO caja.tarifas (especialidad_id, importe)
SELECT e.id, t.importe
FROM citas.especialidades e
JOIN (VALUES ('Medicina General', 35.00), ('Cardiología', 60.00), ('Pediatría', 45.00))
    AS t(nombre, importe) ON e.nombre = t.nombre;

-- El pago y su comprobante se emiten en el mismo registro.
CREATE TABLE caja.pagos (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cita_id BIGINT NOT NULL UNIQUE REFERENCES citas.reservas(id),
    paciente VARCHAR(201) NOT NULL,
    dni VARCHAR(8) NOT NULL,
    especialidad VARCHAR(100) NOT NULL,
    inicio_cita TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    importe NUMERIC(10, 2) NOT NULL CHECK (importe > 0),
    metodo VARCHAR(14) NOT NULL CHECK (metodo IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA')),
    tipo VARCHAR(8) NOT NULL CHECK (tipo IN ('BOLETA', 'FACTURA')),
    usuario VARCHAR(40) NOT NULL,
    registrado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
