package pe.edu.solidaridad.clinica;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class ExamenService {

    private final HistoriaService historias;
    private final ExamenRepository examenes;

    ExamenService(HistoriaService historias, ExamenRepository examenes) {
        this.historias = historias;
        this.examenes = examenes;
    }

    List<Examen> porConsulta(long pacienteId, long consultaId) {
        historias.consulta(pacienteId, consultaId);
        return examenes.porConsulta(consultaId);
    }

    Examen solicitar(long pacienteId, long consultaId, String nombre, String medico) {
        historias.consulta(pacienteId, consultaId);
        return examenes.solicitar(consultaId, nombre.strip(), medico);
    }

    List<ExamenRepository.Pendiente> pendientes() {
        return examenes.pendientes();
    }

    Examen registrarResultado(long id, String resultado, String usuario) {
        return examenes.registrarResultado(id, resultado.strip(), usuario).orElseThrow(() ->
                examenes.existe(id)
                        ? new ResponseStatusException(HttpStatus.CONFLICT, "Este examen ya tiene un resultado registrado.")
                        : new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud de examen no encontrada."));
    }
}
