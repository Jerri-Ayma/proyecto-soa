ALTER TABLE citas.reservas
    ADD COLUMN modalidad VARCHAR(12) NOT NULL DEFAULT 'PRESENCIAL',
    ADD CONSTRAINT ck_reserva_modalidad CHECK (modalidad IN ('PRESENCIAL', 'TELECONSULTA'));
