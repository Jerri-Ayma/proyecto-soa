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

    RecetaService(HistoriaService historias, RecetaRepository recetas) {
        this.historias = historias;
        this.recetas = recetas;
    }

    Optional<Receta> consultar(long pacienteId, long consultaId) {
        historias.consulta(pacienteId, consultaId);
        return recetas.porConsulta(consultaId);
    }

    @Transactional
    public Receta emitir(long pacienteId, long consultaId, String medico, List<Receta.Medicamento> medicamentos) {
        historias.consulta(pacienteId, consultaId);
        var datos = medicamentos.stream().map(Receta.Medicamento::sinEspaciosExteriores).toList();
        return recetas.crear(consultaId, medico, datos)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Esta consulta ya tiene una receta emitida."));
    }
}
