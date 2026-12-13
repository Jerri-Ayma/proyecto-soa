package pe.edu.solidaridad.pacientes;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.solidaridad.pacientes.AuditoriaPacientes.Accion;

@Service
class PacienteService {

    record BajaPaciente(Accion accion, PacienteRespuesta paciente) {}

    record Pagina(int pagina, int size, long total, boolean haySiguiente, List<PacienteRespuesta> resultados) {}

    private final PacienteRepository pacientes;
    private final AuditoriaPacientes auditoria;

    PacienteService(PacienteRepository pacientes, AuditoriaPacientes auditoria) {
        this.pacientes = pacientes;
        this.auditoria = auditoria;
    }

    @Transactional
    public PacienteRespuesta registrar(NuevoPaciente solicitud, String usuario) {
        return guardar(new Paciente(solicitud, Instant.now()), Accion.CREADO, usuario);
    }

    @Transactional
    public PacienteRespuesta editar(long id, NuevoPaciente solicitud, String usuario) {
        Paciente paciente = pacientes.bloquear(id).orElseThrow(PacienteService::noEncontrado);
        paciente.actualizar(solicitud);
        return guardar(paciente, Accion.EDITADO, usuario);
    }

    @Transactional
    public BajaPaciente darDeBaja(long id, String usuario, boolean permiteEliminar) {
        Paciente paciente = pacientes.bloquear(id).orElseThrow(PacienteService::noEncontrado);
        if (!permiteEliminar || pacientes.tieneVinculos(id)) {
            if (paciente.estaActivo()) {
                paciente.desactivar();
                auditoria.registrar(id, Accion.DESACTIVADO, usuario);
            }
            return new BajaPaciente(Accion.DESACTIVADO, paciente.aRespuesta());
        }
        pacientes.delete(paciente);
        auditoria.registrar(id, Accion.ELIMINADO, usuario);
        return new BajaPaciente(Accion.ELIMINADO, null);
    }

    private PacienteRespuesta guardar(Paciente paciente, Accion accion, String usuario) {
        PacienteRespuesta respuesta;
        try {
            respuesta = pacientes.saveAndFlush(paciente).aRespuesta();
        } catch (DataIntegrityViolationException error) {
            if (esDniDuplicado(error)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "El DNI ya está registrado.");
            }
            throw error;
        }
        auditoria.registrar(respuesta.id(), accion, usuario);
        return respuesta;
    }

    private static boolean esDniDuplicado(DataIntegrityViolationException error) {
        if (!(error.getMostSpecificCause() instanceof PSQLException postgres)
                || !"23505".equals(postgres.getSQLState())) {
            return false;
        }
        ServerErrorMessage detalle = postgres.getServerErrorMessage();
        return detalle != null && "uq_pacientes_dni".equals(detalle.getConstraint());
    }

    Pagina listar(int pagina, int tamano) {
        var resultado = pacientes.findAll(PageRequest.of(pagina, tamano, Sort.by("id")));
        return new Pagina(pagina, tamano, resultado.getTotalElements(), resultado.hasNext(),
                resultado.map(Paciente::aRespuesta).getContent());
    }

    PacienteRespuesta buscarPorId(long id) {
        return pacientes.findById(id)
                .map(Paciente::aRespuesta)
                .orElseThrow(PacienteService::noEncontrado);
    }

    PacienteRespuesta buscarPorDni(String dni) {
        return pacientes.findByDni(dni)
                .map(Paciente::aRespuesta)
                .orElseThrow(PacienteService::noEncontrado);
    }

    private static ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado.");
    }
}
