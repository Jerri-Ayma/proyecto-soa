package pe.edu.solidaridad.citas;

import java.time.LocalDateTime;

record CitaAgenda(long id, String paciente, long especialidadId, String especialidad, LocalDateTime inicio, Estado estado) {

    enum Estado { PROGRAMADA, ATENDIDA, CANCELADA, NO_ASISTIO }

    public String getCodigoReserva() {
        return Cita.codigoReserva(id);
    }
}
