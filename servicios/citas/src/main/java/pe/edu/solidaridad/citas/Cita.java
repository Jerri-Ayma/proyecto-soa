package pe.edu.solidaridad.citas;

import java.time.LocalDateTime;

public record Cita(long id, long pacienteId, long especialidadId, LocalDateTime inicio, String estado,
                   boolean pagoRegistrado, String modalidad, boolean satisfaccionRegistrada) {

    public String getCodigoReserva() {
        return codigoReserva(id);
    }

    static String codigoReserva(long id) {
        return "CITA-" + id;
    }
}
