package pe.edu.solidaridad.pacientes;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class PacienteService {

    private final PacienteRepository pacientes;

    PacienteService(PacienteRepository pacientes) {
        this.pacientes = pacientes;
    }

    PacienteRespuesta registrar(NuevoPaciente solicitud) {
        try {
            return pacientes.saveAndFlush(new Paciente(solicitud)).aRespuesta();
        } catch (DataIntegrityViolationException error) {
            if (esDniDuplicado(error)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "El DNI ya está registrado.");
            }
            throw error;
        }
    }

    private static boolean esDniDuplicado(DataIntegrityViolationException error) {
        if (!(error.getMostSpecificCause() instanceof PSQLException postgres)
                || !"23505".equals(postgres.getSQLState())) {
            return false;
        }
        ServerErrorMessage detalle = postgres.getServerErrorMessage();
        return detalle != null && "uq_pacientes_dni".equals(detalle.getConstraint());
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
