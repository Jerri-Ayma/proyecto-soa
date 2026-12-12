ALTER TABLE citas.reservas ADD COLUMN calificacion_satisfaccion SMALLINT;

ALTER TABLE citas.reservas ADD CONSTRAINT ck_reserva_calificacion
    CHECK (calificacion_satisfaccion IS NULL OR
           (estado = 'ATENDIDA' AND calificacion_satisfaccion BETWEEN 1 AND 5));
