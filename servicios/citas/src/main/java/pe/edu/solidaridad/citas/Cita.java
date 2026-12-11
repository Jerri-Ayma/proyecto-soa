package pe.edu.solidaridad.citas;

import java.time.LocalDateTime;

public record Cita(long id, long pacienteId, long especialidadId, LocalDateTime inicio, String estado,
                   boolean pagoRegistrado, String modalidad) {

    public String getCodigoReserva() {
        return "CITA-" + id;
    }
}
