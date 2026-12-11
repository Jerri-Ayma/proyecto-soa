package pe.edu.solidaridad.clinica;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class HistoriaService {

    private final HistoriaRepository historias;

    HistoriaService(HistoriaRepository historias) {
        this.historias = historias;
    }

    List<Consulta> historia(long pacienteId) {
        if (!historias.pacienteExiste(pacienteId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado.");
        }
        return historias.historia(pacienteId);
    }

    Consulta consulta(long pacienteId, long consultaId) {
        return historias.consulta(pacienteId, consultaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consulta no encontrada."));
    }

    @Transactional
    public Consulta registrar(long pacienteId, String medico, NuevaConsulta solicitud) {
        if (!historias.atender(pacienteId, solicitud)) {
            HistoriaRepository.EstadoCita cita = historias.estadoCita(pacienteId, solicitud.citaId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Cita no encontrada para este paciente."));
            if ("PROGRAMADA".equals(cita.estado()) && !cita.pagoRegistrado()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Registra el pago en Caja antes de atender esta cita.");
            }
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La cita cambió o ya no está programada. Actualiza la historia del paciente.");
        }
        return historias.guardar(pacienteId, medico, solicitud);
    }
}
