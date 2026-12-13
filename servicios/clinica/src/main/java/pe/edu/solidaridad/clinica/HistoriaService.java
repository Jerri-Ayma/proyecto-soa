package pe.edu.solidaridad.clinica;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class HistoriaService {
    private static final int RESULTADOS_POR_PAGINA = 20;

    private final HistoriaRepository historias;
    private final AuditoriaClinica auditoria;

    HistoriaService(HistoriaRepository historias, AuditoriaClinica auditoria) {
        this.historias = historias;
        this.auditoria = auditoria;
    }

    BusquedaConsultas buscar(String dni, String nombre, LocalDate fecha, int pagina) {
        if (dni.isBlank() && nombre.isBlank() && fecha == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa un DNI, nombre o fecha de consulta.");
        }
        if (!dni.isEmpty() && !dni.matches("[0-9]{8}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El DNI debe tener ocho dígitos.");
        }
        if (nombre.length() > 201) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre es demasiado largo.");
        }
        if (fecha != null && (fecha.getYear() < 1 || fecha.getYear() > 9999)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha está fuera del rango admitido.");
        }
        long offset = ((long) pagina - 1) * RESULTADOS_POR_PAGINA;
        var resultados = historias.buscar(dni, nombre, fecha, RESULTADOS_POR_PAGINA + 1, offset);
        boolean haySiguiente = resultados.size() > RESULTADOS_POR_PAGINA;
        return new BusquedaConsultas(pagina, haySiguiente,
                haySiguiente ? resultados.subList(0, RESULTADOS_POR_PAGINA) : resultados);
    }

    @Transactional
    public List<Consulta> historia(long pacienteId, String usuario) {
        verificarPaciente(pacienteId);
        List<Consulta> consultas = historias.historia(pacienteId);
        auditoria.registrar(pacienteId, null, AuditoriaClinica.Accion.HISTORIA, usuario);
        return consultas;
    }

    @Transactional
    public Consulta detalle(long pacienteId, long consultaId, String usuario) {
        Consulta consulta = consulta(pacienteId, consultaId);
        auditoria.registrar(pacienteId, consultaId, AuditoriaClinica.Accion.CONSULTA, usuario);
        return consulta;
    }

    void verificarPaciente(long pacienteId) {
        if (!historias.pacienteExiste(pacienteId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado.");
        }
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
