package pe.edu.solidaridad.clinica;

import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class RecetaService {

    private final HistoriaService historias;
    private final RecetaRepository recetas;
    private final AuditoriaClinica auditoria;

    RecetaService(HistoriaService historias, RecetaRepository recetas, AuditoriaClinica auditoria) {
        this.historias = historias;
        this.recetas = recetas;
        this.auditoria = auditoria;
    }

    @Transactional
    public Optional<Receta> consultar(long pacienteId, long consultaId, String usuario) {
        historias.consulta(pacienteId, consultaId);
        var receta = recetas.porConsulta(consultaId);
        auditoria.registrar(pacienteId, consultaId, AuditoriaClinica.Accion.RECETA, usuario);
        return receta;
    }

    @Transactional
    public List<Receta> porPaciente(long pacienteId, String usuario) {
        historias.verificarPaciente(pacienteId);
        var resultado = recetas.porPaciente(pacienteId);
        auditoria.registrar(pacienteId, null, AuditoriaClinica.Accion.RECETAS, usuario);
        return resultado;
    }

    @Transactional
    public Receta emitir(long pacienteId, long consultaId, String medico, List<Receta.Medicamento> medicamentos) {
        historias.consulta(pacienteId, consultaId);
        var datos = medicamentos.stream().map(Receta.Medicamento::sinEspaciosExteriores).toList();
        return recetas.crear(consultaId, medico, datos)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Esta consulta ya tiene una receta emitida."));
    }
}
