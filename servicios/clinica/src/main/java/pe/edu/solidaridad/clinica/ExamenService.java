package pe.edu.solidaridad.clinica;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class ExamenService {

    private final HistoriaService historias;
    private final ExamenRepository examenes;
    private final AuditoriaClinica auditoria;

    ExamenService(HistoriaService historias, ExamenRepository examenes, AuditoriaClinica auditoria) {
        this.historias = historias;
        this.examenes = examenes;
        this.auditoria = auditoria;
    }

    @Transactional
    public List<Examen> porConsulta(long pacienteId, long consultaId, String usuario) {
        historias.consulta(pacienteId, consultaId);
        List<Examen> resultados = examenes.porConsulta(consultaId);
        auditoria.registrar(pacienteId, consultaId, AuditoriaClinica.Accion.EXAMENES, usuario);
        return resultados;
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
