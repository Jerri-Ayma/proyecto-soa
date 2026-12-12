ALTER TABLE citas.reservas
    ADD CONSTRAINT fk_reserva_paciente FOREIGN KEY (paciente_id) REFERENCES public.pacientes(id);
